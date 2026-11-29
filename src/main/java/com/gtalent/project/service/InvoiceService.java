package com.gtalent.project.service;

import com.gtalent.project.model.Invoice;
import com.gtalent.project.model.InvoiceDto.*;
import com.gtalent.project.model.InvoiceItem;
import com.gtalent.project.model.Student;
import com.gtalent.project.model.StudentDto.StudentSummaryResponse;
import com.gtalent.project.repository.InvoiceRepository;
import com.gtalent.project.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final StudentRepository studentRepository;
    private final PromotionEngineService promotionEngineService;
    private final EnrollmentService enrollmentService;

    @Transactional(rollbackFor = Exception.class)
    public InvoiceResponse createInvoice(CreateRequest req) {
        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new RuntimeException("找不到學生"));

        if (invoiceRepository.existsByStudentIdAndStatusNot(student.getId(), Invoice.InvoiceStatus.VOID)) {
            throw new RuntimeException("Existing invoice must be voided before creating a new invoice for this student.");
        }

        PreviewResponse preview = promotionEngineService.calculateBilling(req.studentId(), req.courseIds(), req.bookCourseIds(), req.manualItems());

        String invoiceNo = "INV-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM")) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Invoice invoice = Invoice.builder()
                .invoiceNo(invoiceNo)
                .student(student)
                .studentName(student.getName())
                .gradeLevel(student.getGradeLevel())
                .termName(req.termName())
                .standardTotal(preview.standardTotal())
                .stepDiscountTotal(preview.stepDiscountTotal())
                .bookTotal(preview.bookTotal())
                .manualTotal(preview.manualTotal())
                .payableAmount(preview.payableAmount())
                .transferredAmount(BigDecimal.ZERO)
                .paidAmount(BigDecimal.ZERO)
                .status(Invoice.InvoiceStatus.PENDING)
                .dueDate(req.dueDate() != null ? req.dueDate() : LocalDate.now().plusDays(10))
                .createdBy("admin_staff")
                .build();

        for (ItemDetail item : preview.items()) {
            invoice.getItems().add(InvoiceItem.builder()
                    .invoice(invoice)
                    .itemCategory(item.category())
                    .title(item.title())
                    .unitPrice(item.unitPrice())
                    .discountAmount(item.discount())
                    .actualAmount(item.actualAmount())
                    .isCustomPrice("MANUAL_CUSTOM".equalsIgnoreCase(item.category()))
                    .customNote(item.note())
                    .build());
        }

        Invoice savedInvoice = invoiceRepository.save(invoice);
        enrollmentService.syncCurrentCourses(student, req.courseIds());
        return toResponse(savedInvoice);
    }

    @Transactional(rollbackFor = Exception.class)
    public InvoiceResponse replaceAndReissueInvoice(ReplaceRequest req) {
        // 鎖定舊單，避免作廢的同時有人對舊單收款 (款項會掛在作廢單上)，或同一張單被重複作廢
        Invoice oldInvoice = invoiceRepository.findByIdForUpdate(req.oldInvoiceId())
                .orElseThrow(() -> new RuntimeException("找不到原帳單 ID: " + req.oldInvoiceId()));

        if (oldInvoice.getStatus() == Invoice.InvoiceStatus.VOID) {
            throw new RuntimeException("原帳單已作廢，無法重複作廢！");
        }

        // 可結轉金額 = 舊單實收 + 舊單本身由更早帳單結轉而來的金額；
        // 只取 paidAmount 會讓連續換單時前面的已繳款項消失
        BigDecimal credit = calculateTransferableCredit(oldInvoice);

        PreviewResponse preview = promotionEngineService.calculateBilling(
                oldInvoice.getStudent().getId(), req.newCourseIds(), req.bookCourseIds(), req.manualItems());

        String newInvoiceNo = "INV-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM")) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Invoice newInvoice = Invoice.builder()
                .invoiceNo(newInvoiceNo)
                .student(oldInvoice.getStudent())
                .studentName(oldInvoice.getStudentName())
                .gradeLevel(oldInvoice.getGradeLevel())
                .termName(req.termName())
                .standardTotal(preview.standardTotal())
                .stepDiscountTotal(preview.stepDiscountTotal())
                .bookTotal(preview.bookTotal())
                .manualTotal(preview.manualTotal())
                .payableAmount(preview.payableAmount())
                .transferredAmount(credit)
                .paidAmount(BigDecimal.ZERO)
                .dueDate(req.dueDate() != null ? req.dueDate() : LocalDate.now().plusDays(10))
                .replacedFromInvoiceId(oldInvoice.getId())
                .createdBy("admin_staff")
                .build();

        newInvoice.setStatus(statusAfterTransfer(credit, preview.payableAmount()));

        for (ItemDetail item : preview.items()) {
            newInvoice.getItems().add(InvoiceItem.builder()
                    .invoice(newInvoice)
                    .itemCategory(item.category())
                    .title(item.title())
                    .unitPrice(item.unitPrice())
                    .discountAmount(item.discount())
                    .actualAmount(item.actualAmount())
                    .isCustomPrice("MANUAL_CUSTOM".equalsIgnoreCase(item.category()))
                    .customNote(item.note())
                    .build());
        }

        newInvoice = invoiceRepository.save(newInvoice);

        oldInvoice.setStatus(Invoice.InvoiceStatus.VOID);
        oldInvoice.setVoidReason(req.reason() != null ? req.reason() : "加選科目，作廢舊單結轉");
        oldInvoice.setReplacedByInvoiceId(newInvoice.getId());
        invoiceRepository.save(oldInvoice);
        enrollmentService.syncCurrentCourses(oldInvoice.getStudent(), req.newCourseIds());

        return toResponse(newInvoice);
    }

    static BigDecimal calculateTransferableCredit(Invoice invoice) {
        BigDecimal paid = invoice.getPaidAmount() != null ? invoice.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal transferred = invoice.getTransferredAmount() != null ? invoice.getTransferredAmount() : BigDecimal.ZERO;
        return paid.add(transferred);
    }

    static Invoice.InvoiceStatus statusAfterTransfer(BigDecimal credit, BigDecimal payableAmount) {
        if (credit.compareTo(payableAmount) >= 0) {
            return Invoice.InvoiceStatus.PAID;
        }
        if (credit.signum() > 0) {
            return Invoice.InvoiceStatus.PARTIAL;
        }
        return Invoice.InvoiceStatus.PENDING;
    }

    @Transactional(readOnly = true)
    public Page<InvoiceResponse> getInvoices(Pageable pageable) {
        return invoiceRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Long id) {
        Invoice invoice = invoiceRepository.findById(id).orElseThrow(() -> new RuntimeException("找不到帳單: " + id));
        return toResponse(invoice);
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        Student student = invoice.getStudent();
        StudentSummaryResponse studentResponse = student == null ? null : new StudentSummaryResponse(
                student.getId(), student.getName(), student.getSchoolName(), student.getGradeLevel(),
                student.getParentName(), student.getParentPhone(), student.getStatus().name(),
                student.getFamilyGroup() != null ? student.getFamilyGroup().getId() : null,
                student.getNote()
        );
        List<InvoiceItemResponse> items = invoice.getItems().stream()
                .map(item -> new InvoiceItemResponse(
                        item.getId(), item.getCourseId(), item.getItemCategory(), item.getTitle(),
                        item.getUnitPrice(), item.getDiscountAmount(), item.getActualAmount(),
                        item.getIsCustomPrice(), item.getCustomNote()
                ))
                .toList();

        return new InvoiceResponse(
                invoice.getId(), invoice.getInvoiceNo(), studentResponse, invoice.getStudentName(),
                invoice.getGradeLevel(), invoice.getTermName(), invoice.getStandardTotal(),
                invoice.getStepDiscountTotal(), invoice.getBookTotal(), invoice.getManualTotal(), invoice.getPayableAmount(),
                invoice.getTransferredAmount(), invoice.getPaidAmount(), invoice.getStatus(),
                invoice.getDueDate(), invoice.getVoidReason(), invoice.getReplacedByInvoiceId(),
                invoice.getReplacedFromInvoiceId(), invoice.getCreatedBy(), invoice.getCreatedAt(), items
        );
    }
}
