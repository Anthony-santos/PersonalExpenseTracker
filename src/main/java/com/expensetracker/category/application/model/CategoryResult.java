package com.expensetracker.category.application.model;

import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.TransactionType;

import java.time.Instant;
import java.util.UUID;

public record CategoryResult(UUID id, String name, TransactionType type, Instant createdAt) {
    public static CategoryResult from(Category category) {
        return new CategoryResult(category.id(), category.name(), category.type(), category.createdAt());
    }

    @Override
    public String toString() {
        return "CategoryResult[id=" + id + "]";
    }
}
