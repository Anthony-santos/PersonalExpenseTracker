package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.application.port.FamilyGroupRepository;

import java.util.Objects;
import java.util.UUID;

public final class GetFamilyGroup implements GetFamilyGroupUseCase {
    private final FamilyGroupRepository groups;

    public GetFamilyGroup(FamilyGroupRepository groups) {
        this.groups = Objects.requireNonNull(groups);
    }

    @Override
    public FamilyGroupResult execute(UUID actor, UUID familyId) {
        return FamilyGroupResult.from(FamilyAccess.current(groups, actor, familyId).group());
    }
}
