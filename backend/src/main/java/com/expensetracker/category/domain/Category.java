package com.expensetracker.category.domain;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.shared.domain.TransactionType;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Category(UUID id, FinancialScope scope, UUID userId, UUID familyGroupId,
                       String name, TransactionType type, UUID createdBy, Instant createdAt) {
    public Category {
        Objects.requireNonNull(id, "Category ID is required");
        Objects.requireNonNull(scope, "Financial scope is required");
        Objects.requireNonNull(type, "Transaction type is required");
        Objects.requireNonNull(createdBy, "Creator is required");
        Objects.requireNonNull(createdAt, "Creation time is required");

        boolean validOwner = switch (scope) {
            case PERSONAL -> createdBy.equals(userId) && familyGroupId == null;
            case FAMILY -> userId == null && familyGroupId != null;
        };
        if (!validOwner) {
            throw new IllegalArgumentException("Invalid category ownership");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name is required");
        }
        name = name.strip();
        if (name.codePointCount(0, name.length()) > 100 || name.indexOf('\0') >= 0
                || !StandardCharsets.UTF_8.newEncoder().canEncode(name)) {
            throw new IllegalArgumentException("Invalid category name");
        }
    }

    public static Category personal(UUID id, UUID actor, String name, TransactionType type, Instant at) {
        return new Category(id, FinancialScope.PERSONAL, actor, null, name, type, actor, at);
    }

    public static Category family(UUID id, UUID familyId, UUID actor, String name, TransactionType type, Instant at) {
        return new Category(id, FinancialScope.FAMILY, null, familyId, name, type, actor, at);
    }

    public Category update(String newName, TransactionType newType, boolean referenced) {
        Objects.requireNonNull(newType, "Transaction type is required");
        if (referenced && type != newType) {
            throw new IllegalStateException("A referenced category cannot change type");
        }
        return new Category(id, scope, userId, familyGroupId, newName, newType, createdBy, createdAt);
    }

    public void requireDeletable(boolean referenced) {
        if (referenced) {
            throw new IllegalStateException("A referenced category cannot be deleted");
        }
    }

    @Override
    public String toString() {
        return "Category[id=" + id + "]";
    }
}
