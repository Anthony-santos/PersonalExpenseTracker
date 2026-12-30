package com.expensetracker.auth.application.model;

import java.time.Duration;

public record IssuedAccessToken(String accessToken, long expiresIn) {
    public static final Duration LIFETIME = Duration.ofMinutes(30);

    public IssuedAccessToken {
        if (accessToken == null || accessToken.isBlank() || expiresIn != LIFETIME.toSeconds()) {
            throw new IllegalArgumentException("Invalid issued access token");
        }
    }

    @Override
    public String toString() {
        return "IssuedAccessToken[redacted]";
    }
}
