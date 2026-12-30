package com.expensetracker.transaction.application.model;

import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.transaction.domain.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResult(UUID id, String description, BigDecimal amount, TransactionType type,
                                UUID categoryId, LocalDate date, Instant createdAt, Instant updatedAt) {
    public static TransactionResult from(Transaction entry) {
        return new TransactionResult(entry.id(), entry.description(), entry.amount().value(), entry.type(),
                entry.categoryId(), entry.date(), entry.createdAt(), entry.updatedAt());
    }

    @Override
    public String toString() {
        return "TransactionResult[id=" + id + "]";
    }
}
