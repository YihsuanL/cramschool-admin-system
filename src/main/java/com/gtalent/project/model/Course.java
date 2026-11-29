package com.gtalent.project.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "courses")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 30)
    private String courseCode;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false, length = 20)
    private String category;
    @Column(nullable = false, length = 20)
    private String targetStage;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal standardPrice;
    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal bookPrice = BigDecimal.valueOf(800);
    private String teacherName;
    private String classroom;
    private String weeklySchedule;
    @Builder.Default
    private Boolean isActive = true;
}
