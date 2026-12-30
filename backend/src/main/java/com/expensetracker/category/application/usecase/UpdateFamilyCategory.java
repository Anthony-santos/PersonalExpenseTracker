package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.category.application.port.FamilyCategoryAccess;
import com.expensetracker.shared.domain.TransactionType;

import java.util.Objects;
import java.util.UUID;

public final class UpdateFamilyCategory implements UpdateFamilyCategoryUseCase {
    private final FamilyCategoryAccess access;
    private final CategoryRepository categories;
    private final CategoryUsageReader usage;

    public UpdateFamilyCategory(FamilyCategoryAccess access, CategoryRepository categories, CategoryUsageReader usage) {
        this.access = Objects.requireNonNull(access);
        this.categories = Objects.requireNonNull(categories);
        this.usage = Objects.requireNonNull(usage);
    }

    @Override
    public FamilyCategoryResult execute(UUID actor, UUID familyId, UUID categoryId, String name, TransactionType type) {
        FamilyCategories.requireContext(actor, familyId);
        access.requireWrite(actor, familyId);
        if (type == null) {
            throw new IllegalArgumentException("Category type is required");
        }
        var current = FamilyCategories.find(categories, familyId, categoryId);
        boolean referenced = current.type() != type
                && CategoryOperations.query(() -> usage.isFamilyReferenced(familyId, categoryId));
        var updated = CategoryOperations.update(current, name, type, referenced);
        FamilyCategories.requireUnique(categories, updated);
        CategoryOperations.write(() -> categories.updateFamily(updated));
        return FamilyCategoryResult.from(updated);
    }
}
