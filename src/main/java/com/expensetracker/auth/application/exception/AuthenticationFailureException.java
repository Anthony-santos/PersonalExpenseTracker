package com.expensetracker.auth.application.exception;

public final class AuthenticationFailureException extends RuntimeException {
    public AuthenticationFailureException() {
        super("Authentication could not be completed", null, false, true);
    }
}
