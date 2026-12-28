package com.expensetracker.shared.application.model;

import java.util.List;

public record Page<T>(List<T> items, int page, int size, long totalElements) {
    public Page {
        items = List.copyOf(items);
        if (page < 0 || size < 1 || size > 100 || items.size() > size || totalElements < items.size()) {
            throw new IllegalArgumentException("Invalid page");
        }
    }

    public long totalPages() {
        return Math.ceilDiv(totalElements, size);
    }
}
