package com.gtalent.project.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class InvoiceDto {
    public record ManualItem(String title, BigDecimal amount, String note) {}

    public record ItemDetail(String title, String category, BigDecimal unitPrice, BigDecimal discount, BigDecimal actualAmount, String note) {}

    public record PreviewRequest(Long studentId, List<Long> courseIds, List<Long> bookCourseIds, List<ManualItem> manualItems) {}

    public record PreviewResponse(
        Long studentId,
        BigDecimal standardTotal,
        BigDecimal stepDiscountTotal,
        BigDecimal bookTotal,
        BigDecimal manualTotal,
        BigDecimal payableAmount,
        List<ItemDetail> items
    ) {}

    public record CreateRequest(Long studentId, String termName, LocalDate dueDate, List<Long> courseIds, List<Long> bookCourseIds, List<ManualItem> manualItems) {}

    public record ReplaceRequest(Long oldInvoiceId, String reason, String termName, LocalDate dueDate, List<Long> newCourseIds, List<Long> bookCourseIds, List<ManualItem> manualItems) {}

    public record InvoiceItemResponse(
        Long id,
        Long courseId,
        String itemCategory,
        String title,
        BigDecimal unitPrice,
        BigDecimal discountAmount,
        BigDecimal actualAmount,
        Boolean isCustomPrice,
        String customNote
    ) {}

    public record InvoiceResponse(
        Long id,
        String invoiceNo,
        StudentDto.StudentSummaryResponse student,
        String studentName,
        String gradeLevel,
        String termName,
        BigDecimal standardTotal,
        BigDecimal stepDiscountTotal,
        BigDecimal bookTotal,
        BigDecimal manualTotal,
        BigDecimal payableAmount,
        BigDecimal transferredAmount,
        BigDecimal paidAmount,
        Invoice.InvoiceStatus status,
        LocalDate dueDate,
        String voidReason,
        Long replacedByInvoiceId,
        Long replacedFromInvoiceId,
        String createdBy,
        LocalDateTime createdAt,
        List<InvoiceItemResponse> items
    ) {}
}
