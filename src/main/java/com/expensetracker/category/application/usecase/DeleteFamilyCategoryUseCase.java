package com.expensetracker.category.application.usecase;

import java.util.UUID;

public interface DeleteFamilyCategoryUseCase {
    void execute(UUID actor, UUID familyId, UUID categoryId);
}
