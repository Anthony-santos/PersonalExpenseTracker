package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.shared.domain.TransactionType;

import java.util.Objects;
import java.util.UUID;

public final class UpdateCategory implements UpdateCategoryUseCase {
    private final CategoryRepository categories;
    private final CategoryUsageReader usage;

    public UpdateCategory(CategoryRepository categories, CategoryUsageReader usage) {
        this.categories = Objects.requireNonNull(categories);
        this.usage = Objects.requireNonNull(usage);
    }

    @Override
    public CategoryResult execute(UUID actor, UUID categoryId, String name, TransactionType type) {
        if (type == null) {
            throw new IllegalArgumentException("Category type is required");
        }
        var current = PersonalCategories.find(categories, actor, categoryId);
        boolean referenced = current.type() != type
                && CategoryOperations.query(() -> usage.isPersonalReferenced(actor, categoryId));
        var updated = CategoryOperations.update(current, name, type, referenced);
        PersonalCategories.requireUnique(categories, updated);
        CategoryOperations.write(() -> categories.updatePersonal(updated));
        return CategoryResult.from(updated);
    }
}
