package com.gtalent.project.controller;

import com.gtalent.project.model.ApiResponse;
import com.gtalent.project.model.FamilyGroupDto;
import com.gtalent.project.service.FamilyGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/family-groups", "/family-groups", "/family_groups"})
@RequiredArgsConstructor
public class FamilyGroupController {

    private final FamilyGroupService familyGroupService;

    @GetMapping
    public ApiResponse<List<FamilyGroupDto>> getFamilyGroups() {
        return ApiResponse.success(familyGroupService.getFamilyGroups());
    }
}
