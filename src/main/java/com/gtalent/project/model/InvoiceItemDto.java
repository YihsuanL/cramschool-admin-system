package com.gtalent.project.model;

import java.math.BigDecimal;

public record InvoiceItemDto(
        Long id,
        Long invoiceId,
        String invoiceNo,
        Long courseId,
        String itemCategory,
        String title,
        BigDecimal unitPrice,
        BigDecimal discountAmount,
        BigDecimal actualAmount,
        Boolean isCustomPrice,
        String customNote
) {}
