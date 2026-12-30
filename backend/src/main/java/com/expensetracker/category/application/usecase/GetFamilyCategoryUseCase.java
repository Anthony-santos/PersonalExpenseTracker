package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.FamilyCategoryResult;

import java.util.UUID;

public interface GetFamilyCategoryUseCase {
    FamilyCategoryResult execute(UUID actor, UUID familyId, UUID categoryId);
}
