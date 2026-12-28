package com.expensetracker.category.application.model;

import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.TransactionType;

import java.time.Instant;
import java.util.UUID;

public record FamilyCategoryResult(UUID id, UUID familyGroupId, String name, TransactionType type,
                                   UUID createdBy, Instant createdAt) {
    public static FamilyCategoryResult from(Category category) {
        return new FamilyCategoryResult(category.id(), category.familyGroupId(), category.name(),
                category.type(), category.createdBy(), category.createdAt());
    }

    @Override
    public String toString() {
        return "FamilyCategoryResult[id=" + id + "]";
    }
}
