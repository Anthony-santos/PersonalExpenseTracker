package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.shared.domain.TransactionType;

import java.util.UUID;

public interface CreateCategoryUseCase {
    CategoryResult execute(UUID actor, String name, TransactionType type);
}
