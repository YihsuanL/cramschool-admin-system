package com.gtalent.project.service;

import com.gtalent.project.model.FamilyGroupDto;
import com.gtalent.project.repository.FamilyGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FamilyGroupService {

    private final FamilyGroupRepository familyGroupRepository;

    @Transactional(readOnly = true)
    public List<FamilyGroupDto> getFamilyGroups() {
        return familyGroupRepository.findAll().stream()
                .map(familyGroup -> new FamilyGroupDto(
                        familyGroup.getId(),
                        familyGroup.getParentName(),
                        familyGroup.getParentPhone(),
                        familyGroup.getAddress(),
                        familyGroup.getCreatedAt()
                ))
                .toList();
    }
}
