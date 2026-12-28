package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.shared.domain.TransactionType;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListCategories implements ListCategoriesUseCase {
    private final CategoryRepository categories;

    public ListCategories(CategoryRepository categories) {
        this.categories = Objects.requireNonNull(categories);
    }

    @Override
    public List<CategoryResult> execute(UUID actor, TransactionType type) {
        PersonalCategories.requireActor(actor);
        return PersonalCategories.query(() -> categories.listPersonal(actor, type)).stream()
                .filter(category -> PersonalCategories.ownedBy(category, actor))
                .filter(category -> type == null || category.type() == type)
                .map(CategoryResult::from)
                .toList();
    }
}
