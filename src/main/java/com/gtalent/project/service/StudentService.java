
package com.gtalent.project.service;

import com.gtalent.project.model.Course;
import com.gtalent.project.model.Enrollment;
import com.gtalent.project.model.FamilyGroup;
import com.gtalent.project.model.Student;
import com.gtalent.project.model.StudentDto.*;
import com.gtalent.project.repository.CourseRepository;
import com.gtalent.project.repository.EnrollmentRepository;
import com.gtalent.project.repository.FamilyGroupRepository;
import com.gtalent.project.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final FamilyGroupRepository familyGroupRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(rollbackFor = Exception.class)
    public StudentDetailResponse createStudent(CreateStudentRequest req) {
        FamilyGroup familyGroup = null;
        if (req.familyGroupId() != null) {
            familyGroup = familyGroupRepository.findById(req.familyGroupId())
                    .orElseThrow(() -> new RuntimeException("找不到家庭群組 ID: " + req.familyGroupId()));
        } else if (StringUtils.hasText(req.parentPhone())) {
            // 未選擇手足（無 familyGroupId）時，電話號碼不可與現有學員重複
            if (studentRepository.existsByParentPhone(req.parentPhone())) {
                throw new RuntimeException("該家長電話號碼已存在，若為兄弟姊妹請選擇「關聯手足／家庭群組」！");
            }
            familyGroup = familyGroupRepository.save(FamilyGroup.builder()
                    .parentName(req.parentName())
                    .parentPhone(req.parentPhone())
                    .build());
        }

        Student student = studentRepository.save(Student.builder()
                .name(req.name())
                .schoolName(req.schoolName())
                .gradeLevel(req.gradeLevel())
                .parentName(req.parentName())
                .parentPhone(req.parentPhone())
                .emergencyPhone(req.emergencyPhone())
                .familyGroup(familyGroup)
                .note(req.note())
                .build());

        if (req.courseIds() != null) {
            for (Long cId : req.courseIds()) {
                Course c = courseRepository.findById(cId)
                        .orElseThrow(() -> new RuntimeException("找不到課程 ID: " + cId));
                enrollmentRepository.save(Enrollment.builder()
                        .student(student)
                        .course(c)
                        .joinedDate(LocalDate.now())
                        .build());
            }
        }

        eventPublisher.publishEvent(new EsSyncEventListener.StudentSyncEvent(student.getId()));
        return getStudentDetail(student.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public StudentDetailResponse updateStudent(Long id, UpdateStudentRequest req) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("找不到學生 ID: " + id));

        FamilyGroup familyGroup = null;
        if (req.familyGroupId() != null) {
            familyGroup = familyGroupRepository.findById(req.familyGroupId())
                    .orElseThrow(() -> new RuntimeException("找不到家庭群組 ID: " + req.familyGroupId()));
        } else if (StringUtils.hasText(req.parentPhone())) {
            // 未選擇手足時，電話不可與「其他」學員重複
            if (studentRepository.existsByParentPhoneAndIdNot(req.parentPhone(), id)) {
                throw new RuntimeException("該家長電話號碼已存在，若為兄弟姊妹請選擇「關聯手足／家庭群組」！");
            }
            familyGroup = familyGroupRepository.findByParentPhone(req.parentPhone())
                    .orElseGet(() -> familyGroupRepository.save(FamilyGroup.builder()
                            .parentName(req.parentName())
                            .parentPhone(req.parentPhone())
                            .build()));
        }

        student.setName(req.name());
        student.setSchoolName(req.schoolName());
        student.setGradeLevel(req.gradeLevel());
        student.setParentName(req.parentName());
        student.setParentPhone(req.parentPhone());
        if (req.emergencyPhone() != null) {
            student.setEmergencyPhone(req.emergencyPhone());
        }
        student.setNote(req.note());
        student.setFamilyGroup(familyGroup);
        studentRepository.save(student);

        if (familyGroup != null) {
            familyGroup.setParentName(req.parentName());
            familyGroup.setParentPhone(req.parentPhone());
            familyGroupRepository.save(familyGroup);
        }

        eventPublisher.publishEvent(new EsSyncEventListener.StudentSyncEvent(student.getId()));
        return getStudentDetail(student.getId());
    }

    public StudentDetailResponse getStudentDetail(Long id) {
        Student s = studentRepository.findById(id).orElseThrow(() -> new RuntimeException("找不到學生 ID: " + id));
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdAndIsActiveTrue(id);
        List<String> courseNames = enrollments.stream().map(e -> e.getCourse().getName()).toList();
        return new StudentDetailResponse(
                s.getId(), s.getName(), s.getSchoolName(), s.getGradeLevel(),
                s.getParentName(), s.getParentPhone(), s.getStatus().name(),
                s.getFamilyGroup() != null ? s.getFamilyGroup().getId() : null,
                s.getNote(), courseNames
        );
    }

    @Transactional(readOnly = true)
    public Page<StudentSummaryResponse> getStudents(Pageable pageable) {
        return studentRepository.findAll(pageable).map(student -> new StudentSummaryResponse(
                student.getId(), student.getName(), student.getSchoolName(), student.getGradeLevel(),
                student.getParentName(), student.getParentPhone(), student.getStatus().name(),
                student.getFamilyGroup() != null ? student.getFamilyGroup().getId() : null,
                student.getNote()
        ));
    }
}