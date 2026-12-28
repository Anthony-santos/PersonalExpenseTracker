package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyGroupResult;

import java.util.UUID;

public interface GetFamilyGroupUseCase {
    FamilyGroupResult execute(UUID actor, UUID familyId);
}
