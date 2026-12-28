package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.category.domain.Category;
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
                && PersonalCategories.query(() -> usage.isPersonalReferenced(actor, categoryId));
        Category updated;
        try {
            updated = current.update(name, type, referenced);
        } catch (IllegalStateException inUse) {
            throw new CategoryException(CategoryException.Reason.IN_USE);
        }
        PersonalCategories.requireUnique(categories, updated);
        PersonalCategories.write(() -> categories.updatePersonal(updated));
        return CategoryResult.from(updated);
    }
}
