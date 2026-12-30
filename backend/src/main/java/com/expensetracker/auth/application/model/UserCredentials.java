package com.expensetracker.auth.application.model;

import java.util.Objects;
import java.util.UUID;

public record UserCredentials(UUID userId, String passwordHash) {
    public UserCredentials {
        Objects.requireNonNull(userId, "User ID is required");
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Stored password hash is required");
        }
    }

    @Override
    public String toString() {
        return "UserCredentials[redacted]";
    }
}
