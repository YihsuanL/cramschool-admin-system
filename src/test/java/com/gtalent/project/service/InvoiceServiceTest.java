package com.gtalent.project.service;

import com.gtalent.project.model.Invoice;
import com.gtalent.project.model.Invoice.InvoiceStatus;
import com.gtalent.project.model.InvoiceDto.InvoiceResponse;
import com.gtalent.project.model.InvoiceDto.ItemDetail;
import com.gtalent.project.model.InvoiceDto.CreateRequest;
import com.gtalent.project.model.InvoiceDto.PreviewResponse;
import com.gtalent.project.model.InvoiceDto.ReplaceRequest;
import com.gtalent.project.model.Student;
import com.gtalent.project.repository.InvoiceRepository;
import com.gtalent.project.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock private InvoiceRepository invoiceRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private PromotionEngineService promotionEngineService;
    @Mock private EnrollmentService enrollmentService;
    @InjectMocks private InvoiceService invoiceService;

    /** 模擬資料庫：save 時配發 id 並記住實體，findByIdForUpdate 從這裡取回 */
    private final Map<Long, Invoice> db = new HashMap<>();
    private final AtomicLong ids = new AtomicLong(100);
    private Student student;

    @BeforeEach
    void setUp() {
        student = Student.builder().id(1L).name("王小明").gradeLevel("國二")
                .parentName("王媽媽").parentPhone("0912000000").build();

        lenient().when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> {
            Invoice i = inv.getArgument(0);
            if (i.getId() == null) i.setId(ids.incrementAndGet());
            db.put(i.getId(), i);
            return i;
        });
        lenient().when(invoiceRepository.findByIdForUpdate(anyLong()))
                .thenAnswer(inv -> Optional.ofNullable(db.get(inv.<Long>getArgument(0))));
    }

    private Invoice existingInvoice(BigDecimal payable, BigDecimal transferred, BigDecimal paid, InvoiceStatus status) {
        Invoice invoice = Invoice.builder()
                .invoiceNo("INV-OLD-" + ids.get()).student(student).studentName(student.getName())
                .gradeLevel(student.getGradeLevel()).termName("2026年11月份學費")
                .payableAmount(payable).transferredAmount(transferred).paidAmount(paid)
                .status(status).createdBy("admin_staff").build();
        return invoiceRepository.save(invoice);
    }

    private void previewReturnsPayable(String payable) {
        BigDecimal amount = new BigDecimal(payable);
        when(promotionEngineService.calculateBilling(eq(1L), anyList(), anyList(), any())).thenReturn(new PreviewResponse(
                1L, amount, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, amount,
                List.of(new ItemDetail("國二數學", "JUNIOR_STANDARD", amount, BigDecimal.ZERO, amount, null))));
    }

    private ReplaceRequest reissue(Long oldId) {
        return new ReplaceRequest(oldId, "月中加選", "2026年11月份學費", null, List.of(10L, 11L), List.of(), List.of());
    }

    @Test
    void creditIncludesAmountAlreadyTransferredIntoOldInvoice() {
        // A 單繳 2000 → 換成 B 單 (結轉 2000、B 單本身尚未收款) → 再換 C 單
        Invoice invoiceB = existingInvoice(new BigDecimal("3800"), new BigDecimal("2000"), BigDecimal.ZERO,
                InvoiceStatus.PARTIAL);
        previewReturnsPayable("5400");

        InvoiceResponse invoiceC = invoiceService.replaceAndReissueInvoice(reissue(invoiceB.getId()));

        assertThat(invoiceC.transferredAmount()).isEqualByComparingTo("2000");
        assertThat(invoiceC.status()).isEqualTo(InvoiceStatus.PARTIAL);
    }

    @Test
    void creditCombinesTransferredAndPaidAmounts() {
        Invoice invoiceB = existingInvoice(new BigDecimal("3800"), new BigDecimal("2000"), new BigDecimal("1000"),
                InvoiceStatus.PARTIAL);
        previewReturnsPayable("5400");

        InvoiceResponse invoiceC = invoiceService.replaceAndReissueInvoice(reissue(invoiceB.getId()));

        assertThat(invoiceC.transferredAmount()).isEqualByComparingTo("3000");
    }

    @Test
    void creditSurvivesAChainOfThreeReissues() {
        Invoice invoiceA = existingInvoice(new BigDecimal("2000"), BigDecimal.ZERO, new BigDecimal("2000"),
                InvoiceStatus.PAID);
        previewReturnsPayable("5400");

        Long invoiceB = invoiceService.replaceAndReissueInvoice(reissue(invoiceA.getId())).id();
        Long invoiceC = invoiceService.replaceAndReissueInvoice(reissue(invoiceB)).id();
        InvoiceResponse invoiceD = invoiceService.replaceAndReissueInvoice(reissue(invoiceC));

        assertThat(invoiceD.transferredAmount()).isEqualByComparingTo("2000");
        assertThat(db.get(invoiceA.getId()).getStatus()).isEqualTo(InvoiceStatus.VOID);
        assertThat(db.get(invoiceB).getStatus()).isEqualTo(InvoiceStatus.VOID);
        assertThat(db.get(invoiceC).getStatus()).isEqualTo(InvoiceStatus.VOID);
        assertThat(db.get(invoiceC).getReplacedByInvoiceId()).isEqualTo(invoiceD.id());
    }

    @Test
    void newInvoiceIsPaidWhenCreditCoversIt() {
        Invoice old = existingInvoice(new BigDecimal("5400"), BigDecimal.ZERO, new BigDecimal("5400"),
                InvoiceStatus.PAID);
        previewReturnsPayable("3800");

        assertThat(invoiceService.replaceAndReissueInvoice(reissue(old.getId())).status())
                .isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    void newInvoiceIsPendingWhenNothingWasPaid() {
        Invoice old = existingInvoice(new BigDecimal("2000"), BigDecimal.ZERO, BigDecimal.ZERO,
                InvoiceStatus.PENDING);
        previewReturnsPayable("3800");

        assertThat(invoiceService.replaceAndReissueInvoice(reissue(old.getId())).status())
                .isEqualTo(InvoiceStatus.PENDING);
    }

    @Test
    void oldInvoiceIsReadWithRowLock() {
        Invoice old = existingInvoice(new BigDecimal("2000"), BigDecimal.ZERO, BigDecimal.ZERO,
                InvoiceStatus.PENDING);
        previewReturnsPayable("3800");

        invoiceService.replaceAndReissueInvoice(reissue(old.getId()));

        verify(invoiceRepository).findByIdForUpdate(old.getId());
        verify(invoiceRepository, never()).findById(any());
    }

    @Test
    void voidInvoiceCannotBeReissuedAgain() {
        Invoice old = existingInvoice(new BigDecimal("2000"), BigDecimal.ZERO, new BigDecimal("2000"),
                InvoiceStatus.VOID);

        assertThatThrownBy(() -> invoiceService.replaceAndReissueInvoice(reissue(old.getId())))
                .hasMessageContaining("已作廢");
    }
    @Test
    void creatingInvoiceSynchronizesCurrentCourses() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        previewReturnsPayable("2000");
        CreateRequest request = new CreateRequest(1L, "2026 term 1", null, List.of(10L), List.of(), List.of());

        invoiceService.createInvoice(request);

        verify(enrollmentService).syncCurrentCourses(student, List.of(10L));
    }

    @Test
    void reissuingInvoiceSynchronizesCurrentCourses() {
        Invoice old = existingInvoice(new BigDecimal("2000"), BigDecimal.ZERO, BigDecimal.ZERO, InvoiceStatus.PENDING);
        previewReturnsPayable("3800");

        invoiceService.replaceAndReissueInvoice(reissue(old.getId()));

        verify(enrollmentService).syncCurrentCourses(student, List.of(10L, 11L));
    }

    @Test
    void creatingInvoiceRequiresExistingInvoiceToBeVoided() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(invoiceRepository.existsByStudentIdAndStatusNot(1L, InvoiceStatus.VOID)).thenReturn(true);
        CreateRequest request = new CreateRequest(1L, "2026 term 1", null, List.of(10L), List.of(), List.of());

        assertThatThrownBy(() -> invoiceService.createInvoice(request))
                .hasMessageContaining("voided");

        verify(invoiceRepository, never()).save(any(Invoice.class));
    }
}
