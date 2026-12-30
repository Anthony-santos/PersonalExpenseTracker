package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyGroupResult;

import java.util.UUID;

public interface CreateFamilyGroupUseCase {
    FamilyGroupResult execute(UUID actor, String name);
}
