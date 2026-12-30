package com.expensetracker.auth.controller;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
    @Override
    public String toString() {
        return "LoginResponse[redacted]";
    }
}
