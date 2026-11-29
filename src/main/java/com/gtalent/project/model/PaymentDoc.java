package com.gtalent.project.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Document(indexName = "payments_search")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PaymentDoc {
    @Id
    private Long id;
    @Field(type = FieldType.Long)
    private Long invoiceId;
    @Field(type = FieldType.Long)
    private Long studentId;
    @Field(type = FieldType.Text)
    private String studentName;
    @Field(type = FieldType.Keyword)
    private String receiptNo;
    @Field(type = FieldType.Keyword)
    private String payMethod;
    @Field(type = FieldType.Keyword)
    private String transferLastFive;
    @Field(type = FieldType.Double)
    private BigDecimal amount;
    @Field(type = FieldType.Text)
    private String note;
    @Field(type = FieldType.Date)
    private LocalDateTime receivedAt;
}
