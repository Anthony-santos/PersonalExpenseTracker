package com.expensetracker.category.application.usecase;

import java.util.UUID;

public interface DeleteCategoryUseCase {
    void execute(UUID actor, UUID categoryId);
}
