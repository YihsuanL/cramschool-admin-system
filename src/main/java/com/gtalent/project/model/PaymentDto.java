package com.gtalent.project.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class PaymentDto {
    public record PaymentResponse(
        Long id,
        String receiptNo,
        Long invoiceId,
        Long studentId,
        BigDecimal amount,
        String payMethod,
        String transferLastFive,
        String receivedBy,
        String note,
        LocalDateTime receivedAt
    ) {}

    public record ProcessRequest(
        Long invoiceId,
        BigDecimal amount,
        Payment.PaymentMethod payMethod,
        String transferLastFive,
        String note,
        String receivedBy
    ) {}

    public record ReceiptPrintResponse(
        String receiptNo,
        String invoiceNo,
        String studentName,
        String gradeLevel,
        String termName,
        BigDecimal totalPayable,
        BigDecimal transferredAmount,
        BigDecimal actualPaid,
        String payMethod,
        String transferLastFive,
        String receivedBy,
        LocalDateTime receivedAt,
        List<InvoiceDto.ItemDetail> items
    ) {}
}
