package com.gtalent.project.model;

import java.util.List;

public class StudentDto {
    public record CreateStudentRequest(
        String name,
        String schoolName,
        String gradeLevel,
        String parentName,
        String parentPhone,
        String emergencyPhone,
        Long familyGroupId,
        String note,
        List<Long> courseIds
    ) {}

    public record UpdateStudentRequest(
        String name,
        String schoolName,
        String gradeLevel,
        String parentName,
        String parentPhone,
        String emergencyPhone,
        Long familyGroupId,
        String note
    ) {}

    public record StudentDetailResponse(
        Long id,
        String name,
        String schoolName,
        String gradeLevel,
        String parentName,
        String parentPhone,
        String status,
        Long familyGroupId,
        String note,
        List<String> enrolledCourses
    ) {}

    public record StudentSummaryResponse(
        Long id,
        String name,
        String schoolName,
        String gradeLevel,
        String parentName,
        String parentPhone,
        String status,
        Long familyGroupId,
        String note
    ) {}
}
