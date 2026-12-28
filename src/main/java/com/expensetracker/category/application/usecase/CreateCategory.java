package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.TransactionType;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class CreateCategory implements CreateCategoryUseCase {
    private final CategoryRepository categories;
    private final Clock clock;

    public CreateCategory(CategoryRepository categories, Clock clock) {
        this.categories = Objects.requireNonNull(categories);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public CategoryResult execute(UUID actor, String name, TransactionType type) {
        PersonalCategories.requireActor(actor);
        if (type == null) {
            throw new IllegalArgumentException("Category type is required");
        }
        var category = Category.personal(UUID.randomUUID(), actor, name, type, clock.instant());
        PersonalCategories.requireUnique(categories, category);
        PersonalCategories.write(() -> categories.insertPersonal(category));
        return CategoryResult.from(category);
    }
}
