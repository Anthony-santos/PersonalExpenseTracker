package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.category.application.port.FamilyCategoryAccess;

import java.util.Objects;
import java.util.UUID;

public final class DeleteFamilyCategory implements DeleteFamilyCategoryUseCase {
    private final FamilyCategoryAccess access;
    private final CategoryRepository categories;
    private final CategoryUsageReader usage;

    public DeleteFamilyCategory(FamilyCategoryAccess access, CategoryRepository categories, CategoryUsageReader usage) {
        this.access = Objects.requireNonNull(access);
        this.categories = Objects.requireNonNull(categories);
        this.usage = Objects.requireNonNull(usage);
    }

    @Override
    public void execute(UUID actor, UUID familyId, UUID categoryId) {
        FamilyCategories.requireContext(actor, familyId);
        access.requireWrite(actor, familyId);
        var current = FamilyCategories.find(categories, familyId, categoryId);
        boolean referenced = CategoryOperations.query(() -> usage.isFamilyReferenced(familyId, categoryId));
        CategoryOperations.requireDeletable(current, referenced);
        CategoryOperations.write(() -> categories.deleteFamily(familyId, categoryId));
    }
}
