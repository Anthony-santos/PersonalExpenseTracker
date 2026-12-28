package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.shared.domain.TransactionType;

import java.util.UUID;

public interface UpdateFamilyCategoryUseCase {
    FamilyCategoryResult execute(UUID actor, UUID familyId, UUID categoryId, String name, TransactionType type);
}
