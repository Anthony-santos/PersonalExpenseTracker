package com.expensetracker.shared.controller;

import java.util.UUID;

public final class RequestIds {
    private RequestIds() {}

    public static UUID parse(String value) {
        if (value == null || value.length() != 36) {
            throw new IllegalArgumentException("Invalid UUID");
        }
        UUID id = UUID.fromString(value);
        if (!id.toString().equalsIgnoreCase(value)) {
            throw new IllegalArgumentException("Invalid UUID");
        }
        return id;
    }
}
