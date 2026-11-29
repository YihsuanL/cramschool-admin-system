package com.gtalent.project.controller;

import com.gtalent.project.model.ApiResponse;
import com.gtalent.project.model.StudentDoc;
import com.gtalent.project.model.StudentDto.*;
import com.gtalent.project.service.EsSearchService;
import com.gtalent.project.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/students", "/students"})
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final EsSearchService esSearchService;

    @PostMapping
    public ApiResponse<StudentDetailResponse> createStudent(@RequestBody CreateStudentRequest req) {
        return ApiResponse.success(studentService.createStudent(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<StudentDetailResponse> updateStudent(
            @PathVariable Long id,
            @RequestBody UpdateStudentRequest req
    ) {
        return ApiResponse.success(studentService.updateStudent(id, req));
    }

    @GetMapping
    public ApiResponse<Page<StudentSummaryResponse>> getStudents(Pageable pageable) {
        return ApiResponse.success(studentService.getStudents(pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<StudentDetailResponse> getStudent(@PathVariable Long id) {
        return ApiResponse.success(studentService.getStudentDetail(id));
    }

    @GetMapping("/search")
    public ApiResponse<List<StudentDoc>> search(@RequestParam String keyword) {
        return ApiResponse.success(esSearchService.searchStudents(keyword));
    }
}
