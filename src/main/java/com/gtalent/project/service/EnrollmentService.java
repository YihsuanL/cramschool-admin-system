package com.gtalent.project.service;

import com.gtalent.project.model.Enrollment;
import com.gtalent.project.model.EnrollmentDto;
import com.gtalent.project.model.Course;
import com.gtalent.project.model.Student;
import com.gtalent.project.repository.CourseRepository;
import com.gtalent.project.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;

    @Transactional(readOnly = true)
    public List<EnrollmentDto> getActiveEnrollments() {
        return enrollmentRepository.findByIsActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void syncCurrentCourses(Student student, Collection<Long> courseIds) {
        Set<Long> selectedCourseIds = courseIds == null ? Set.of() : Set.copyOf(courseIds);
        List<Course> selectedCourses = courseRepository.findAllById(selectedCourseIds);
        if (selectedCourses.size() != selectedCourseIds.size()) {
            throw new RuntimeException("找不到指定的課程");
        }

        Map<Long, Enrollment> enrollmentsByCourseId = enrollmentRepository.findByStudentId(student.getId()).stream()
                .collect(Collectors.toMap(enrollment -> enrollment.getCourse().getId(), Function.identity()));

        enrollmentsByCourseId.values().forEach(enrollment ->
                enrollment.setIsActive(selectedCourseIds.contains(enrollment.getCourse().getId()))
        );

        for (Course course : selectedCourses) {
            Enrollment enrollment = enrollmentsByCourseId.get(course.getId());
            if (enrollment == null) {
                enrollmentRepository.save(Enrollment.builder()
                        .student(student)
                        .course(course)
                        .joinedDate(LocalDate.now())
                        .isActive(true)
                        .build());
            } else {
                enrollment.setIsActive(true);
            }
        }
    }

    private EnrollmentDto toResponse(Enrollment enrollment) {
        return new EnrollmentDto(
                enrollment.getId(),
                enrollment.getStudent().getId(),
                enrollment.getStudent().getName(),
                enrollment.getCourse().getId(),
                enrollment.getCourse().getName(),
                enrollment.getJoinedDate(),
                enrollment.getIsActive()
        );
    }
}
