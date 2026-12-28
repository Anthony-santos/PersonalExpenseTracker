package com.expensetracker.family.application.exception;

public final class FamilyException extends RuntimeException {
    public enum Reason {
        NOT_FOUND, INSUFFICIENT_PERMISSION, ARCHIVED, CONFLICT, PERSISTENCE_FAILURE
    }

    private final Reason reason;

    public FamilyException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
