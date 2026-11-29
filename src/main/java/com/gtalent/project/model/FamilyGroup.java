package com.gtalent.project.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "family_groups")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FamilyGroup {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 50)
    private String parentName;
    @Column(nullable = false, length = 20)
    private String parentPhone;
    private String address;
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
