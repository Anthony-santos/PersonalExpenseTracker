package com.expensetracker.category.controller;

import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.shared.domain.TransactionType;

import java.time.Instant;
import java.util.UUID;

public record CategoryResponse(UUID id, String name, TransactionType type, Instant createdAt) {
    static CategoryResponse from(CategoryResult result) {
        return new CategoryResponse(result.id(), result.name(), result.type(), result.createdAt());
    }
}
