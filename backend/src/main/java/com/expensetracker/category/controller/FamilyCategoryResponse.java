package com.expensetracker.category.controller;

import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.shared.domain.TransactionType;

import java.time.Instant;
import java.util.UUID;

public record FamilyCategoryResponse(UUID id, String name, TransactionType type, Instant createdAt,
                                     UUID familyGroupId, UUID createdBy) {
    static FamilyCategoryResponse from(FamilyCategoryResult result) {
        return new FamilyCategoryResponse(result.id(), result.name(), result.type(), result.createdAt(),
                result.familyGroupId(), result.createdBy());
    }
}
