package com.expensetracker.transaction.application.exception;

public final class TransactionException extends RuntimeException {
    public enum Reason { NOT_FOUND, INSUFFICIENT_PERMISSION, ARCHIVED, CONFLICT, PERSISTENCE_FAILURE }

    private final Reason reason;

    public TransactionException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
