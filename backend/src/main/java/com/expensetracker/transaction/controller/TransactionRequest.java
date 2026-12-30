package com.expensetracker.transaction.controller;

import com.expensetracker.shared.controller.RequestIds;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.transaction.application.model.TransactionCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransactionRequest(@NotBlank String description, @NotNull BigDecimal amount,
                                 @NotBlank String type, @NotBlank String categoryId, @NotBlank String date) {
    TransactionCommand command() {
        if (amount == null || type == null) throw new IllegalArgumentException("Missing transaction data");
        return new TransactionCommand(description, new Money(amount), TransactionType.valueOf(type),
                RequestIds.parse(categoryId), TransactionFilters.parseDate(date));
    }

    @Override
    public String toString() {
        return "TransactionRequest";
    }
}
