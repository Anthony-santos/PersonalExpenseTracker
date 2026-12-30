package com.expensetracker.user.application.model;

import java.time.Instant;
import java.util.UUID;

public record GetCurrentUserResult(UUID id, String name, String email, Instant createdAt) {
    @Override
    public String toString() {
        return "GetCurrentUserResult[id=" + id + "]";
    }
}
