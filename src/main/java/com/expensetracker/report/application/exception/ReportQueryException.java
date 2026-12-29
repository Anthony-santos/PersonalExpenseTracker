package com.expensetracker.report.application.exception;

public final class ReportQueryException extends RuntimeException {
    public ReportQueryException() {
        super("Report unavailable");
    }
}
