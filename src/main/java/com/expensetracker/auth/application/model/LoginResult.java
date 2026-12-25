package com.expensetracker.auth.application.model;

public record LoginResult(String accessToken, String tokenType, long expiresIn) {
    public LoginResult(IssuedAccessToken token) {
        this(token.accessToken(), "Bearer", token.expiresIn());
    }

    @Override
    public String toString() {
        return "LoginResult[redacted]";
    }
}
