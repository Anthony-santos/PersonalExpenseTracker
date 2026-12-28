package com.expensetracker.transaction.domain;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.shared.domain.TransactionType;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public record Transaction(UUID id, FinancialScope scope, UUID userId, UUID familyGroupId,
                          CategoryReference category, String description, Money amount, TransactionType type,
                          LocalDate date, UUID createdBy, Instant createdAt, Instant updatedAt) {

    /** Category facts supplied by trusted storage. The owner is a user or family according to scope. */
    public record CategoryReference(UUID id, FinancialScope scope, UUID ownerId, TransactionType type) {
        public CategoryReference {
            Objects.requireNonNull(id, "Category ID is required");
            Objects.requireNonNull(scope, "Category scope is required");
            Objects.requireNonNull(ownerId, "Category owner is required");
            Objects.requireNonNull(type, "Category type is required");
        }
    }

    public Transaction {
        Objects.requireNonNull(id, "Transaction ID is required");
        Objects.requireNonNull(scope, "Scope is required");
        Objects.requireNonNull(category, "Category is required");
        Objects.requireNonNull(amount, "Amount is required");
        Objects.requireNonNull(type, "Type is required");
        Objects.requireNonNull(date, "Date is required");
        Objects.requireNonNull(createdBy, "Creator is required");
        Objects.requireNonNull(createdAt, "Creation time is required");
        Objects.requireNonNull(updatedAt, "Update time is required");

        boolean validOwner = switch (scope) {
            case PERSONAL -> createdBy.equals(userId) && familyGroupId == null;
            case FAMILY -> userId == null && familyGroupId != null;
        };
        if (!validOwner) throw new IllegalArgumentException("Invalid transaction ownership");

        UUID owner = scope == FinancialScope.PERSONAL ? userId : familyGroupId;
        if (category.scope() != scope || !owner.equals(category.ownerId()) || category.type() != type) {
            throw new IllegalArgumentException("Incompatible category");
        }
        if (updatedAt.isBefore(createdAt)) throw new IllegalArgumentException("Update precedes creation");
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description is required");
        }
        description = description.strip();
        if (description.codePointCount(0, description.length()) > 255 || description.indexOf('\0') >= 0
                || !StandardCharsets.UTF_8.newEncoder().canEncode(description)) {
            throw new IllegalArgumentException("Invalid description");
        }
    }

    public static Transaction personal(UUID id, UUID actor, CategoryReference category, String description,
                                       Money amount, TransactionType type, LocalDate date, Instant at) {
        return new Transaction(id, FinancialScope.PERSONAL, actor, null, category, description, amount,
                type, date, actor, at, at);
    }

    public static Transaction family(UUID id, UUID familyId, UUID actor, CategoryReference category,
                                     String description, Money amount, TransactionType type, LocalDate date, Instant at) {
        return new Transaction(id, FinancialScope.FAMILY, null, familyId, category, description, amount,
                type, date, actor, at, at);
    }

    public UUID categoryId() {
        return category.id();
    }

    public Transaction update(CategoryReference category, String description, Money amount,
                              TransactionType type, LocalDate date, Instant at) {
        return new Transaction(id, scope, userId, familyGroupId, category, description, amount,
                type, date, createdBy, createdAt, at);
    }

    @Override
    public String toString() {
        return "Transaction[id=" + id + "]";
    }
}
