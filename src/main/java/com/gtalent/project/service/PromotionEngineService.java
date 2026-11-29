package com.gtalent.project.service;

import com.gtalent.project.model.Course;
import com.gtalent.project.model.FamilyGroup;
import com.gtalent.project.model.InvoiceDto.*;
import com.gtalent.project.model.Student;
import com.gtalent.project.repository.CourseRepository;
import com.gtalent.project.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PromotionEngineService {

    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;

    public PreviewResponse calculateBilling(Long studentId, List<Long> courseIds, List<Long> bookCourseIds, List<ManualItem> manualItems) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("找不到學生 ID: " + studentId));

        List<Course> courses = (courseIds != null && !courseIds.isEmpty())
                ? courseRepository.findAllById(courseIds) : Collections.emptyList();
        Set<Long> selectedBookCourseIds = bookCourseIds == null ? Set.of() : Set.copyOf(bookCourseIds);
        if (!courses.stream().map(Course::getId).collect(java.util.stream.Collectors.toSet()).containsAll(selectedBookCourseIds)) {
            throw new RuntimeException("書費只能選擇本次開單的課程");
        }
        boolean isYoungerSibling = isYoungerSibling(student);

        // 統計國中小階梯科數 (JUNIOR 英數自)
        long juniorCount = courses.stream()
                .filter(c -> "JUNIOR".equalsIgnoreCase(c.getTargetStage()) && !"REVIEW".equalsIgnoreCase(c.getCategory()))
                .count();

        // 階梯單價：2000 - (N - 1) * 100
        BigDecimal juniorUnitPrice = BigDecimal.valueOf(2000);
        BigDecimal juniorDiscountPerCourse = BigDecimal.ZERO;
        if (juniorCount >= 2) {
            juniorDiscountPerCourse = BigDecimal.valueOf((juniorCount - 1) * 100);
            juniorUnitPrice = juniorUnitPrice.subtract(juniorDiscountPerCourse);
        }

        BigDecimal standardTotal = BigDecimal.ZERO;
        BigDecimal stepDiscountTotal = BigDecimal.ZERO;
        BigDecimal bookTotal = BigDecimal.ZERO;
        List<ItemDetail> itemDetails = new ArrayList<>();

        for (Course c : courses) {
            if ("JUNIOR".equalsIgnoreCase(c.getTargetStage()) && !"REVIEW".equalsIgnoreCase(c.getCategory())) {
                standardTotal = standardTotal.add(c.getStandardPrice());
                stepDiscountTotal = stepDiscountTotal.add(juniorDiscountPerCourse);
                itemDetails.add(new ItemDetail(
                        c.getName() + (juniorCount >= 2 ? " (" + juniorCount + "科合報階梯價)" : ""),
                        "JUNIOR_STANDARD",
                        c.getStandardPrice(),
                        juniorDiscountPerCourse,
                        juniorUnitPrice,
                        null
                ));
            } else if ("REVIEW".equalsIgnoreCase(c.getCategory())) {
                standardTotal = standardTotal.add(c.getStandardPrice());
                itemDetails.add(new ItemDetail(c.getName(), "REVIEW_FIXED", c.getStandardPrice(), BigDecimal.ZERO, c.getStandardPrice(), "總複習專案價"));
            } else {
                standardTotal = standardTotal.add(c.getStandardPrice());
                itemDetails.add(new ItemDetail(c.getName(), "SENIOR_FIXED", c.getStandardPrice(), BigDecimal.ZERO, c.getStandardPrice(), "高中固定價"));
            }

            if (selectedBookCourseIds.contains(c.getId())) {
                BigDecimal bookPrice = isYoungerSibling ? BigDecimal.ZERO : c.getBookPrice();
                bookTotal = bookTotal.add(bookPrice);
                itemDetails.add(new ItemDetail(
                        c.getName() + (isYoungerSibling ? " 書費（手足弟妹免收）" : " 書費"),
                        "BOOK_FEE", c.getBookPrice(), BigDecimal.ZERO, bookPrice,
                        isYoungerSibling ? "手足弟妹免書費" : null
                ));
            }
        }

        // 手動特殊價獨立統計 (不計入 N)
        BigDecimal manualTotal = BigDecimal.ZERO;
        if (manualItems != null) {
            for (ManualItem m : manualItems) {
                manualTotal = manualTotal.add(m.amount());
                itemDetails.add(new ItemDetail(m.title(), "MANUAL_CUSTOM", m.amount(), BigDecimal.ZERO, m.amount(), m.note()));
            }
        }

        BigDecimal payableAmount = standardTotal.subtract(stepDiscountTotal).add(bookTotal).add(manualTotal);

        return new PreviewResponse(studentId, standardTotal, stepDiscountTotal, bookTotal, manualTotal, payableAmount, itemDetails);
    }

    private boolean isYoungerSibling(Student student) {
        FamilyGroup familyGroup = student.getFamilyGroup();
        if (familyGroup == null) {
            return false;
        }

        int studentGradeRank = gradeRank(student.getGradeLevel());
        return studentRepository.findByFamilyGroupId(familyGroup.getId()).stream()
                .anyMatch(sibling -> !sibling.getId().equals(student.getId())
                        && gradeRank(sibling.getGradeLevel()) > studentGradeRank);
    }

    private int gradeRank(String gradeLevel) {
        return switch (gradeLevel) {
            case "小五" -> 5;
            case "小六" -> 6;
            case "國一" -> 7;
            case "國二" -> 8;
            case "國三" -> 9;
            case "高一" -> 10;
            case "高二" -> 11;
            case "高三" -> 12;
            default -> Integer.MIN_VALUE;
        };
    }
}
