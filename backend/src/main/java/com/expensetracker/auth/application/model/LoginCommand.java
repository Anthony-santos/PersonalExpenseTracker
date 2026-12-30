package com.expensetracker.auth.application.model;

public record LoginCommand(String email, String password) {
    @Override
    public String toString() {
        return "LoginCommand[redacted]";
    }
}
