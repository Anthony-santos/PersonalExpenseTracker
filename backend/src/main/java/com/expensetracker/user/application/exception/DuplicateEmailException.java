package com.expensetracker.user.application.exception;

public final class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() {
        super("Email is already registered", null, false, true);
    }
}
