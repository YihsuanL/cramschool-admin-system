package com.gtalent.project.model;

import java.util.Objects;
import java.util.Observable;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 32)
    private String invoiceNo;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;
    @Column(nullable = false, length = 50)
    private String studentName;
    @Column(nullable = false, length = 20)
    private String gradeLevel;
    @Column(nullable = false, length = 50)
    private String termName;

    @Builder.Default
    private BigDecimal standardTotal = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal stepDiscountTotal = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal manualTotal = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal bookTotal = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal payableAmount;
    @Builder.Default
    private BigDecimal transferredAmount = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private InvoiceStatus status = InvoiceStatus.PENDING;
    private LocalDate dueDate;
    private String voidReason;
    private Long replacedByInvoiceId;
    private Long replacedFromInvoiceId;
    @Column(nullable = false, length = 50)
    private String createdBy;
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<InvoiceItem> items = new ArrayList<>();

    public enum InvoiceStatus { PENDING, PARTIAL, PAID, VOID }

    public void recordPayment(BigDecimal paymentAmount) {
        if (paymentAmount == null || paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("收款金額必須大於 0");
        }
        BigDecimal paid = Objects.requireNonNullElse(this.paidAmount, BigDecimal.ZERO);
        BigDecimal transferred = Objects.requireNonNullElse(this.transferredAmount, BigDecimal.ZERO);
        BigDecimal remaining = this.payableAmount.subtract(transferred).subtract(paid);

        if (paymentAmount.compareTo(remaining) > 0) {
            throw new IllegalArgumentException(
                    String.format("實收金額 (%s) 不可大於帳單未繳餘額 (%s)！",
                            paymentAmount.stripTrailingZeros().toPlainString(),
                            remaining.stripTrailingZeros().toPlainString())
            );
        }

        this.paidAmount = paid.add(paymentAmount);
        if (this.paidAmount.compareTo(this.payableAmount.subtract(transferred)) == 0) {
            this.status = InvoiceStatus.PAID;
        } else {
            this.status = InvoiceStatus.PARTIAL;
        }
    }
}
