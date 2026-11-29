package com.gtalent.project.service;

import com.gtalent.project.model.Invoice;
import com.gtalent.project.model.Invoice.InvoiceStatus;
import com.gtalent.project.model.Payment;
import com.gtalent.project.model.PaymentDto.ProcessRequest;
import com.gtalent.project.model.Student;
import com.gtalent.project.repository.InvoiceRepository;
import com.gtalent.project.repository.PaymentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String LOCK_KEY = "lock:invoice:pay:7";

    @Mock private InvoiceRepository invoiceRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> valueOps;
    @Mock private ApplicationEventPublisher eventPublisher;
    @InjectMocks private PaymentService paymentService;

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        // 模擬 @Transactional 已開啟交易同步
        TransactionSynchronizationManager.initSynchronization();

        Student student = Student.builder().id(1L).name("王小明").gradeLevel("國二")
                .parentName("王媽媽").parentPhone("0912000000").build();
        invoice = Invoice.builder().id(7L).invoiceNo("INV-202611-ABC123").student(student)
                .studentName("王小明").gradeLevel("國二").termName("2026年11月份學費")
                .payableAmount(new BigDecimal("3800")).createdBy("admin_staff").build();

        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOps);
        lenient().when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        lenient().when(invoiceRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(invoice));
        lenient().when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(55L);
            return p;
        });
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private ProcessRequest pay(String amount) {
        return new ProcessRequest(7L, new BigDecimal(amount), Payment.PaymentMethod.CASH, null, null, "櫃檯A");
    }

    private String acquiredToken() {
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(valueOps).setIfAbsent(eq(LOCK_KEY), token.capture(), any(Duration.class));
        return token.getValue();
    }

    private void completeTransaction(int status) {
        for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
            sync.afterCompletion(status);
        }
    }

    @Test
    void readsInvoiceWithRowLockAndRecordsPayment() {
        paymentService.processPayment(pay("1000"));

        verify(invoiceRepository).findByIdForUpdate(7L);
        verify(invoiceRepository, never()).findById(any());
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("1000");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PARTIAL);
    }

    @Test
    void redisLockIsHeldUntilTransactionCompletes() {
        paymentService.processPayment(pay("1000"));

        // 方法已回傳但交易尚未 commit：鎖不能先放掉
        verify(redisTemplate, never()).execute(any(RedisScript.class), anyList(), any());

        completeTransaction(TransactionSynchronization.STATUS_COMMITTED);

        String token = acquiredToken();
        verify(redisTemplate).execute(any(RedisScript.class), eq(List.of(LOCK_KEY)), eq(token));
    }

    @Test
    void redisLockIsReleasedAfterRollbackToo() {
        invoice.setStatus(InvoiceStatus.VOID);

        assertThatThrownBy(() -> paymentService.processPayment(pay("1000"))).hasMessageContaining("作廢");
        completeTransaction(TransactionSynchronization.STATUS_ROLLED_BACK);

        String token = acquiredToken();
        verify(redisTemplate).execute(any(RedisScript.class), eq(List.of(LOCK_KEY)), eq(token));
    }

    @Test
    void lockReleaseOnlyDeletesOwnToken() {
        paymentService.processPayment(pay("1000"));
        completeTransaction(TransactionSynchronization.STATUS_COMMITTED);

        ArgumentCaptor<RedisScript<?>> script = ArgumentCaptor.forClass(RedisScript.class);
        verify(redisTemplate).execute(script.capture(), anyList(), any());
        assertThat(script.getValue().getScriptAsString()).contains("redis.call('get', KEYS[1]) == ARGV[1]");
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void duplicateSubmitIsRejectedWithoutTouchingInvoice() {
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        assertThatThrownBy(() -> paymentService.processPayment(pay("1000"))).hasMessageContaining("請勿重複提交");

        verify(invoiceRepository, never()).findByIdForUpdate(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void voidInvoiceCannotReceivePayment() {
        invoice.setStatus(InvoiceStatus.VOID);

        assertThatThrownBy(() -> paymentService.processPayment(pay("1000"))).hasMessageContaining("作廢帳單無法收款");
        verify(paymentRepository, never()).save(any());
    }
}
