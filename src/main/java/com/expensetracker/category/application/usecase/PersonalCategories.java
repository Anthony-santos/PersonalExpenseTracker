package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.FinancialScope;

import java.util.Locale;
import java.util.UUID;

import static com.expensetracker.category.application.exception.CategoryException.Reason.*;
import static com.expensetracker.category.application.usecase.CategoryOperations.query;

final class PersonalCategories {
    private PersonalCategories() {}

    static void requireActor(UUID actor) {
        if (actor == null) {
            throw new IllegalArgumentException("Acting user is required");
        }
    }

    static boolean ownedBy(Category category, UUID actor) {
        return category.scope() == FinancialScope.PERSONAL && actor.equals(category.userId());
    }

    static Category find(CategoryRepository repository, UUID actor, UUID id) {
        requireActor(actor);
        if (id == null) {
            throw new IllegalArgumentException("Category ID is required");
        }
        return query(() -> repository.findPersonal(actor, id))
                .filter(category -> id.equals(category.id()) && ownedBy(category, actor))
                .orElseThrow(() -> new CategoryException(NOT_FOUND));
    }

    static void requireUnique(CategoryRepository repository, Category candidate) {
        String key = candidate.name().toLowerCase(Locale.ROOT);
        if (query(() -> repository.existsOtherPersonal(candidate.userId(), candidate.type(), key, candidate.id()))) {
            throw new CategoryException(DUPLICATE_NAME);
        }
    }
}
