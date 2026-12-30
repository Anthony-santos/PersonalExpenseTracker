package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.FinancialScope;

import java.util.Locale;
import java.util.UUID;

import static com.expensetracker.category.application.exception.CategoryException.Reason.DUPLICATE_NAME;
import static com.expensetracker.category.application.exception.CategoryException.Reason.NOT_FOUND;

final class FamilyCategories {
    private FamilyCategories() {}

    static void requireContext(UUID actor, UUID familyId) {
        if (actor == null || familyId == null) {
            throw new IllegalArgumentException("Acting user and family are required");
        }
    }

    static boolean ownedBy(Category category, UUID familyId) {
        return category.scope() == FinancialScope.FAMILY && familyId.equals(category.familyGroupId());
    }

    static Category find(CategoryRepository categories, UUID familyId, UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Category ID is required");
        }
        return CategoryOperations.query(() -> categories.findFamily(familyId, id))
                .filter(category -> id.equals(category.id()) && ownedBy(category, familyId))
                .orElseThrow(() -> new CategoryException(NOT_FOUND));
    }

    static void requireUnique(CategoryRepository categories, Category candidate) {
        String key = candidate.name().toLowerCase(Locale.ROOT);
        if (CategoryOperations.query(() -> categories.existsOtherFamily(candidate.familyGroupId(),
                candidate.type(), key, candidate.id()))) {
            throw new CategoryException(DUPLICATE_NAME);
        }
    }
}
