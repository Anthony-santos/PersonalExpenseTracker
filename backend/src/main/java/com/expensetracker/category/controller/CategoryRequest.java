package com.expensetracker.category.controller;

import com.expensetracker.shared.domain.TransactionType;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record CategoryRequest(@NotBlank String name, @NotBlank String type) {
    TransactionType transactionType() {
        if (type == null) throw new IllegalArgumentException("Missing category type");
        return TransactionType.valueOf(type);
    }

    static TransactionType filter(List<String> types) {
        if (types.isEmpty()) return null;
        if (types.size() != 1) throw new IllegalArgumentException("Expected one category type");
        return TransactionType.valueOf(types.getFirst());
    }
}
