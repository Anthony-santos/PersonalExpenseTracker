package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.TransactionType;

import java.util.function.Supplier;

import static com.expensetracker.category.application.exception.CategoryException.Reason.IN_USE;
import static com.expensetracker.category.application.exception.CategoryException.Reason.PERSISTENCE_FAILURE;

final class CategoryOperations {
    private CategoryOperations() {}

    static Category update(Category current, String name, TransactionType type, boolean referenced) {
        try {
            return current.update(name, type, referenced);
        } catch (IllegalStateException inUse) {
            throw new CategoryException(IN_USE);
        }
    }

    static void requireDeletable(Category current, boolean referenced) {
        try {
            current.requireDeletable(referenced);
        } catch (IllegalStateException inUse) {
            throw new CategoryException(IN_USE);
        }
    }

    static <T> T query(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (CategoryException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            throw new CategoryException(PERSISTENCE_FAILURE);
        }
    }

    static void write(Runnable operation) {
        query(() -> {
            operation.run();
            return null;
        });
    }
}
