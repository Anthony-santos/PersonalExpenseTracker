package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.FamilyCategoryAccess;
import com.expensetracker.shared.domain.TransactionType;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListFamilyCategories implements ListFamilyCategoriesUseCase {
    private final FamilyCategoryAccess access;
    private final CategoryRepository categories;

    public ListFamilyCategories(FamilyCategoryAccess access, CategoryRepository categories) {
        this.access = Objects.requireNonNull(access);
        this.categories = Objects.requireNonNull(categories);
    }

    @Override
    public List<FamilyCategoryResult> execute(UUID actor, UUID familyId, TransactionType type) {
        FamilyCategories.requireContext(actor, familyId);
        access.requireRead(actor, familyId);
        return CategoryOperations.query(() -> categories.listFamily(familyId, type)).stream()
                .filter(category -> FamilyCategories.ownedBy(category, familyId))
                .filter(category -> type == null || category.type() == type)
                .map(FamilyCategoryResult::from)
                .toList();
    }
}
