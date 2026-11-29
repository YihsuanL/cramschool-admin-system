package com.gtalent.project.model;

import java.time.LocalDate;

public record EnrollmentDto(
        Long id,
        Long studentId,
        String studentName,
        Long courseId,
        String courseName,
        LocalDate joinedDate,
        Boolean isActive
) {}
