package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.exception.CategoryException;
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
        boolean referenced = PersonalCategories.query(() -> usage.isPersonalReferenced(actor, categoryId));
        try {
            current.requireDeletable(referenced);
        } catch (IllegalStateException inUse) {
            throw new CategoryException(CategoryException.Reason.IN_USE);
        }
        PersonalCategories.write(() -> categories.deletePersonal(actor, categoryId));
    }
}
