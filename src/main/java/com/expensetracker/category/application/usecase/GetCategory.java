package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;

import java.util.Objects;
import java.util.UUID;

public final class GetCategory implements GetCategoryUseCase {
    private final CategoryRepository categories;

    public GetCategory(CategoryRepository categories) {
        this.categories = Objects.requireNonNull(categories);
    }

    @Override
    public CategoryResult execute(UUID actor, UUID categoryId) {
        return CategoryResult.from(PersonalCategories.find(categories, actor, categoryId));
    }
}
