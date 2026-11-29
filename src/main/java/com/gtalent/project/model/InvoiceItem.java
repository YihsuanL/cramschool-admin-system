package com.gtalent.project.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "invoice_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class InvoiceItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;
    private Long courseId;
    @Column(nullable = false, length = 30)
    private String itemCategory;
    @Column(nullable = false, length = 100)
    private String title;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal actualAmount;
    @Builder.Default
    private Boolean isCustomPrice = false;
    private String customNote;
}
