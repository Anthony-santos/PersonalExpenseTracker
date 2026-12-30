package com.expensetracker.category.application.exception;

public final class CategoryException extends RuntimeException {
    public enum Reason {
        NOT_FOUND, DUPLICATE_NAME, IN_USE, ARCHIVED, INSUFFICIENT_PERMISSION, CONFLICT, PERSISTENCE_FAILURE
    }

    private final Reason reason;

    public CategoryException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
