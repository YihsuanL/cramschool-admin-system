package com.gtalent.project.repository;

import com.gtalent.project.model.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
    Page<Student> findByStatus(Student.StudentStatus status, Pageable pageable);
    boolean existsByFamilyGroupIdAndIdNotAndStatus(Long familyGroupId, Long studentId, Student.StudentStatus status);
    List<Student> findByFamilyGroupId(Long familyGroupId);
    long countByStatus(Student.StudentStatus status);

    // 新增：檢查家長電話是否已存在（新增與修改用）
    boolean existsByParentPhone(String parentPhone);
    boolean existsByParentPhoneAndIdNot(String parentPhone, Long id);
}