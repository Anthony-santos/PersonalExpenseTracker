package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.CategoryResult;

import java.util.UUID;

public interface GetCategoryUseCase {
    CategoryResult execute(UUID actor, UUID categoryId);
}
