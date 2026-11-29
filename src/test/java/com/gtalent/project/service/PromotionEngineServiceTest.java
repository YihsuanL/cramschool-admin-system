package com.gtalent.project.service;

import com.gtalent.project.model.Course;
import com.gtalent.project.model.FamilyGroup;
import com.gtalent.project.model.InvoiceDto.PreviewResponse;
import com.gtalent.project.model.Student;
import com.gtalent.project.repository.CourseRepository;
import com.gtalent.project.repository.StudentRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PromotionEngineServiceTest {

    @Test
    void includesCourseAndReviewBookFeesInInvoicePreview() {
        CourseRepository courseRepository = mock(CourseRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        PromotionEngineService service = new PromotionEngineService(courseRepository, studentRepository);

        Course juniorCourse = Course.builder()
                .id(1L).courseCode("J2-ENG").name("國二英文")
                .category("ENGLISH").targetStage("JUNIOR")
                .standardPrice(new BigDecimal("2000")).bookPrice(new BigDecimal("800"))
                .build();
        Course reviewCourse = Course.builder()
                .id(2L).courseCode("REV-ENG").name("英文總複習")
                .category("REVIEW").targetStage("JUNIOR")
                .standardPrice(new BigDecimal("600")).bookPrice(new BigDecimal("1000"))
                .build();

        when(studentRepository.findById(1L)).thenReturn(Optional.of(Student.builder().id(1L).build()));
        when(courseRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(juniorCourse, reviewCourse));

        PreviewResponse preview = service.calculateBilling(1L, List.of(1L, 2L), List.of(1L, 2L), List.of());

        assertThat(preview.standardTotal()).isEqualByComparingTo("2600");
        assertThat(preview.bookTotal()).isEqualByComparingTo("1800");
        assertThat(preview.payableAmount()).isEqualByComparingTo("4400");
        assertThat(preview.items()).extracting(item -> item.category())
                .containsExactly("JUNIOR_STANDARD", "BOOK_FEE", "REVIEW_FIXED", "BOOK_FEE");
    }

    @Test
    void waivesBookFeesForYoungerSibling() {
        CourseRepository courseRepository = mock(CourseRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        PromotionEngineService service = new PromotionEngineService(courseRepository, studentRepository);
        FamilyGroup familyGroup = FamilyGroup.builder().id(1L).build();
        Student youngerSibling = Student.builder().id(1L).gradeLevel("小五").familyGroup(familyGroup).build();
        Student olderSibling = Student.builder().id(2L).gradeLevel("國二").familyGroup(familyGroup).build();
        Course course = Course.builder()
                .id(1L).courseCode("G5-ENG").name("小五英文")
                .category("ENGLISH").targetStage("JUNIOR")
                .standardPrice(new BigDecimal("2000")).bookPrice(new BigDecimal("800"))
                .build();

        when(studentRepository.findById(1L)).thenReturn(Optional.of(youngerSibling));
        when(studentRepository.findByFamilyGroupId(1L)).thenReturn(List.of(youngerSibling, olderSibling));
        when(courseRepository.findAllById(List.of(1L))).thenReturn(List.of(course));

        PreviewResponse preview = service.calculateBilling(1L, List.of(1L), List.of(1L), List.of());

        assertThat(preview.bookTotal()).isZero();
        assertThat(preview.payableAmount()).isEqualByComparingTo("2000");
        assertThat(preview.items()).filteredOn(item -> item.category().equals("BOOK_FEE"))
                .allSatisfy(item -> assertThat(item.actualAmount()).isZero());
    }

    @Test
    void excludesBookFeesUnlessExplicitlySelected() {
        CourseRepository courseRepository = mock(CourseRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        PromotionEngineService service = new PromotionEngineService(courseRepository, studentRepository);
        Course course = Course.builder()
                .id(1L).courseCode("J2-ENG").name("國二英文")
                .category("ENGLISH").targetStage("JUNIOR")
                .standardPrice(new BigDecimal("2000")).bookPrice(new BigDecimal("800"))
                .build();

        when(studentRepository.findById(1L)).thenReturn(Optional.of(Student.builder().id(1L).gradeLevel("國二").build()));
        when(courseRepository.findAllById(List.of(1L))).thenReturn(List.of(course));

        PreviewResponse preview = service.calculateBilling(1L, List.of(1L), List.of(), List.of());

        assertThat(preview.bookTotal()).isZero();
        assertThat(preview.payableAmount()).isEqualByComparingTo("2000");
        assertThat(preview.items()).noneMatch(item -> item.category().equals("BOOK_FEE"));
    }
}
