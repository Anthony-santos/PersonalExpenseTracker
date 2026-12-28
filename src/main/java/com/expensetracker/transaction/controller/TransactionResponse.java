package com.expensetracker.transaction.controller;

import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.transaction.application.model.TransactionResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(UUID id, String description, BigDecimal amount, TransactionType type,
        UUID categoryId, LocalDate date, Instant createdAt, Instant updatedAt) {
    static TransactionResponse from(TransactionResult result) {
        return new TransactionResponse(result.id(), result.description(), result.amount(), result.type(),
                result.categoryId(), result.date(), result.createdAt(), result.updatedAt());
    }

    @Override
    public String toString() {
        return "TransactionResponse[id=" + id + "]";
    }
}
