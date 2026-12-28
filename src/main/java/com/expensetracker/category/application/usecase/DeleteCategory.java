package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;

import java.util.Objects;
import java.util.UUID;

public final class DeleteCategory implements DeleteCategoryUseCase {
    private final CategoryRepository categories;
    private final CategoryUsageReader usage;

    public DeleteCategory(CategoryRepository categories, CategoryUsageReader usage) {
        this.categories = Objects.requireNonNull(categories);
        this.usage = Objects.requireNonNull(usage);
    }

    @Override
    public void execute(UUID actor, UUID categoryId) {
        var current = PersonalCategories.find(categories, actor, categoryId);
        boolean referenced = CategoryOperations.query(() -> usage.isPersonalReferenced(actor, categoryId));
        CategoryOperations.requireDeletable(current, referenced);
        CategoryOperations.write(() -> categories.deletePersonal(actor, categoryId));
    }
}
