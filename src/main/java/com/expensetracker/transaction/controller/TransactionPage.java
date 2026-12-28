package com.expensetracker.transaction.controller;

import com.expensetracker.shared.application.model.Page;

import java.util.List;
import java.util.function.Function;

public record TransactionPage<T>(List<T> items, int page, int size, long totalElements, long totalPages) {
    static <S, T> TransactionPage<T> from(Page<S> page, Function<S, T> mapper) {
        return new TransactionPage<>(page.items().stream().map(mapper).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }
}
