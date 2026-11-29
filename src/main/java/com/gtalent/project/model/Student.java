package com.gtalent.project.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "students")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Student {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "family_group_id")
    private FamilyGroup familyGroup;
    @Column(nullable = false, length = 50)
    private String name;
    private String schoolName;
    @Column(nullable = false, length = 20)
    private String gradeLevel;
    @Column(nullable = false, length = 50)
    private String parentName;
    @Column(nullable = false, length = 20)
    private String parentPhone;
    private String emergencyPhone;
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private StudentStatus status = StudentStatus.ACTIVE;
    private String note;
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum StudentStatus { ACTIVE, SUSPENDED, LEFT }
}
