package com.expensetracker.user.application.model;

public record RegisterUserCommand(String name, String email, String password) {
    @Override
    public String toString() {
        return "RegisterUserCommand[redacted]";
    }
}
