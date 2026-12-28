package com.expensetracker.transaction.application.model;

import com.expensetracker.shared.domain.Money;
import com.expensetracker.shared.domain.TransactionType;

import java.time.LocalDate;
import java.util.UUID;

public record TransactionCommand(String description, Money amount, TransactionType type,
                                 UUID categoryId, LocalDate date) {
    public TransactionCommand {
        if (amount == null || type == null || categoryId == null || date == null) {
            throw new IllegalArgumentException("Missing transaction data");
        }
    }

    @Override
    public String toString() {
        return "TransactionCommand[type=" + type + "]";
    }
}
