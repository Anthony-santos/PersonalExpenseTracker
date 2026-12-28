package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.FamilyCategoryAccess;

import java.util.Objects;
import java.util.UUID;

public final class GetFamilyCategory implements GetFamilyCategoryUseCase {
    private final FamilyCategoryAccess access;
    private final CategoryRepository categories;

    public GetFamilyCategory(FamilyCategoryAccess access, CategoryRepository categories) {
        this.access = Objects.requireNonNull(access);
        this.categories = Objects.requireNonNull(categories);
    }

    @Override
    public FamilyCategoryResult execute(UUID actor, UUID familyId, UUID categoryId) {
        FamilyCategories.requireContext(actor, familyId);
        access.requireRead(actor, familyId);
        return FamilyCategoryResult.from(FamilyCategories.find(categories, familyId, categoryId));
    }
}
