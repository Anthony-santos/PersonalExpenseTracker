package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.FamilyCategoryAccess;
import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.TransactionType;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class CreateFamilyCategory implements CreateFamilyCategoryUseCase {
    private final FamilyCategoryAccess access;
    private final CategoryRepository categories;
    private final Clock clock;

    public CreateFamilyCategory(FamilyCategoryAccess access, CategoryRepository categories, Clock clock) {
        this.access = Objects.requireNonNull(access);
        this.categories = Objects.requireNonNull(categories);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public FamilyCategoryResult execute(UUID actor, UUID familyId, String name, TransactionType type) {
        FamilyCategories.requireContext(actor, familyId);
        access.requireWrite(actor, familyId);
        if (type == null) {
            throw new IllegalArgumentException("Category type is required");
        }
        var category = Category.family(UUID.randomUUID(), familyId, actor, name, type, clock.instant());
        FamilyCategories.requireUnique(categories, category);
        CategoryOperations.write(() -> categories.insertFamily(category));
        return FamilyCategoryResult.from(category);
    }
}
