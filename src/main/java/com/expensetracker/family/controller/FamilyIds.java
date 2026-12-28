package com.expensetracker.family.controller;

import java.util.UUID;

final class FamilyIds {
    private FamilyIds() {}

    static UUID parse(String value) {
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
