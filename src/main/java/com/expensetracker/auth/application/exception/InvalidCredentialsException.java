package com.expensetracker.auth.application.exception;

public final class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Invalid email or password", null, false, true);
    }
}
