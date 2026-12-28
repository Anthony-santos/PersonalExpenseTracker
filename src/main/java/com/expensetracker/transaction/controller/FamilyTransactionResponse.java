package com.expensetracker.transaction.controller;

import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.transaction.application.model.FamilyTransactionResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record FamilyTransactionResponse(UUID id, String description, BigDecimal amount, TransactionType type,
        UUID categoryId, LocalDate date, Instant createdAt, Instant updatedAt, UUID familyGroupId, UUID createdBy) {
    static FamilyTransactionResponse from(FamilyTransactionResult result) {
        return new FamilyTransactionResponse(result.id(), result.description(), result.amount(), result.type(),
                result.categoryId(), result.date(), result.createdAt(), result.updatedAt(),
                result.familyGroupId(), result.createdBy());
    }

    @Override
    public String toString() {
        return "FamilyTransactionResponse[id=" + id + "]";
    }
}
