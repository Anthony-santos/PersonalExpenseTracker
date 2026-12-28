package com.expensetracker.savingpot.application.exception;

public final class SavingPotException extends RuntimeException {
    public enum Reason {
        NOT_FOUND, INSUFFICIENT_PERMISSION, ARCHIVED, DUPLICATE_NAME, STALE_VERSION, CONFLICT, PERSISTENCE_FAILURE
    }

    private final Reason reason;

    public SavingPotException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
