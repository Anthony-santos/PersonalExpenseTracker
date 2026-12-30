package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.shared.domain.TransactionType;

import java.util.List;
import java.util.UUID;

public interface ListCategoriesUseCase {
    List<CategoryResult> execute(UUID actor, TransactionType type);
}
