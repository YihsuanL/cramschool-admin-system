package com.gtalent.project.model;

import java.time.LocalDateTime;

public record FamilyGroupDto(
        Long id,
        String parentName,
        String parentPhone,
        String address,
        LocalDateTime createdAt
) {}
