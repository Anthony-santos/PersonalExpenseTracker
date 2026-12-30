package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.shared.domain.TransactionType;

import java.util.List;
import java.util.UUID;

public interface ListFamilyCategoriesUseCase {
    List<FamilyCategoryResult> execute(UUID actor, UUID familyId, TransactionType type);
}
