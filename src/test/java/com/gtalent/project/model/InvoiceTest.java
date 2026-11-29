package com.gtalent.project.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceTest {

    @Test
    void paymentsCountTowardsBalanceRemainingAfterTransferredCredit() {
        Invoice invoice = Invoice.builder()
                .payableAmount(new BigDecimal("3800"))
                .transferredAmount(new BigDecimal("2000"))
                .build();

        invoice.recordPayment(new BigDecimal("1000"));
        assertThat(invoice.getStatus()).isEqualTo(Invoice.InvoiceStatus.PARTIAL);
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("1000");

        invoice.recordPayment(new BigDecimal("800"));
        assertThat(invoice.getStatus()).isEqualTo(Invoice.InvoiceStatus.PAID);
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("1800");
    }
}
