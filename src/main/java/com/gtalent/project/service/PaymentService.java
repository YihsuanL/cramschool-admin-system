package com.gtalent.project.service;

import java.math.BigDecimal;
import java.util.Objects;
import com.gtalent.project.model.Invoice;
import com.gtalent.project.model.InvoiceDto.*;
import com.gtalent.project.model.Payment;
import com.gtalent.project.model.PaymentDto.*;
import com.gtalent.project.repository.InvoiceRepository;
import com.gtalent.project.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher eventPublisher;

    /** 只在 value 等於自己的 token 時才刪除，避免刪到別的請求在逾時後重新取得的鎖 */
    private static final DefaultRedisScript<Long> RELEASE_LOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    static final Duration SUBMIT_LOCK_TTL = Duration.ofSeconds(30);

    /**
     * 收款流程的兩道保護：
     * 1. Redis 鎖：擋下重複提交 (例如櫃檯連點兩下)，在交易「結束後」才釋放。
     * 2. 資料庫列鎖 (SELECT ... FOR UPDATE)：保證同一張帳單的金額更新依序進行，
     *    即使 Redis 鎖逾時也不會覆蓋彼此的 paidAmount，也不會與作廢重開同時進行。
     */
    @Transactional(rollbackFor = Exception.class)
    public PaymentResponse processPayment(ProcessRequest req) {
        if (req.amount() == null || req.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("實收金額必須大於 0！");
        }

        String lockKey = "lock:invoice:pay:" + req.invoiceId();
        String lockToken = UUID.randomUUID().toString();
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, lockToken, SUBMIT_LOCK_TTL);
        if (!Boolean.TRUE.equals(acquired)) {
            throw new RuntimeException("該帳單收款處理中，請勿重複提交！");
        }
        releaseLockAfterTransaction(lockKey, lockToken);

        Invoice invoice = invoiceRepository.findByIdForUpdate(req.invoiceId())
                .orElseThrow(() -> new RuntimeException("找不到帳單 ID: " + req.invoiceId()));

        if (invoice.getStatus() == Invoice.InvoiceStatus.PAID) throw new RuntimeException("該帳單已結清！");
        if (invoice.getStatus() == Invoice.InvoiceStatus.VOID) throw new RuntimeException("作廢帳單無法收款！");

        // 檢查實收金額是否大於未繳餘額（應收 - 已轉入抵扣 - 已繳金額）
        BigDecimal paid = Objects.requireNonNullElse(invoice.getPaidAmount(), BigDecimal.ZERO);
        BigDecimal transferred = Objects.requireNonNullElse(invoice.getTransferredAmount(), BigDecimal.ZERO);
        BigDecimal remaining = invoice.getPayableAmount().subtract(transferred).subtract(paid);
        if (req.amount().compareTo(remaining) > 0) {
            throw new IllegalArgumentException(
                    String.format("實收金額 (%s) 不可大於帳單未繳餘額 (%s)！",
                            req.amount().stripTrailingZeros().toPlainString(),
                            remaining.stripTrailingZeros().toPlainString())
            );
        }

        String receiptNo = "REC-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Payment payment = paymentRepository.save(Payment.builder()
                .receiptNo(receiptNo)
                .invoice(invoice)
                .student(invoice.getStudent())
                .amount(req.amount())
                .payMethod(req.payMethod())
                .transferLastFive(req.transferLastFive())
                .receivedBy(StringUtils.hasText(req.receivedBy()) ? req.receivedBy() : "櫃檯人員")
                .note(req.note())
                .build());

        invoice.recordPayment(req.amount());
        invoiceRepository.save(invoice);

        eventPublisher.publishEvent(new EsSyncEventListener.PaymentSyncEvent(payment.getId()));
        return toResponse(payment);
    }

    /**
     * 原本在 finally 裡釋放鎖，但那時交易尚未 commit，下一個請求可能讀到舊的 paidAmount。
     * 改為註冊在交易完成 (commit 或 rollback) 之後才釋放。
     */
    private void releaseLockAfterTransaction(String lockKey, String lockToken) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    releaseLock(lockKey, lockToken);
                }
            });
        } else {
            // 本方法標註 @Transactional，正常不會走到這裡；若發生則交由 TTL 自動過期
            log.warn("processPayment 未在交易中執行，收款鎖將於 {} 後自動過期: {}", SUBMIT_LOCK_TTL, lockKey);
        }
    }

    private void releaseLock(String lockKey, String lockToken) {
        try {
            redisTemplate.execute(RELEASE_LOCK_SCRIPT, List.of(lockKey), lockToken);
        } catch (Exception e) {
            // 釋放失敗時鎖會在 TTL 後自動過期；資料正確性由資料庫列鎖保證
            log.error("釋放收款鎖失敗 {}: {}", lockKey, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> getPayments(Pageable pageable) {
        return paymentRepository.findAllByOrderByReceivedAtDesc(pageable).map(this::toResponse);
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getReceiptNo(),
                payment.getInvoice().getId(),
                payment.getStudent().getId(),
                payment.getAmount(),
                payment.getPayMethod().name(),
                payment.getTransferLastFive(),
                payment.getReceivedBy(),
                payment.getNote(),
                payment.getReceivedAt()
        );
    }

    public ReceiptPrintResponse getReceiptForPrint(String receiptNo) {
        Payment payment = paymentRepository.findByReceiptNo(receiptNo)
                .orElseThrow(() -> new RuntimeException("找不到收據: " + receiptNo));
        Invoice inv = payment.getInvoice();

        List<ItemDetail> items = inv.getItems().stream().map(it -> new ItemDetail(
                it.getTitle(), it.getItemCategory(), it.getUnitPrice(), it.getDiscountAmount(), it.getActualAmount(), it.getCustomNote()
        )).toList();

        return new ReceiptPrintResponse(
                payment.getReceiptNo(), inv.getInvoiceNo(), inv.getStudentName(),
                inv.getGradeLevel(), inv.getTermName(), inv.getPayableAmount(),
                inv.getTransferredAmount(), payment.getAmount(),
                payment.getPayMethod().name(), payment.getTransferLastFive(),
                payment.getReceivedBy(), payment.getReceivedAt(), items
        );
    }
}
