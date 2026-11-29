package com.gtalent.project.repository;

import com.gtalent.project.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByStudentIdAndIsActiveTrue(Long studentId);
    List<Enrollment> findByStudentId(Long studentId);
    List<Enrollment> findByIsActiveTrue();
}
