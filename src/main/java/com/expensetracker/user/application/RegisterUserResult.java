package com.expensetracker.user.application;

import java.time.Instant;
import java.util.UUID;

public record RegisterUserResult(UUID id, String name, String email, Instant createdAt) {
    @Override
    public String toString() {
        return "RegisterUserResult[id=" + id + "]";
    }
}
