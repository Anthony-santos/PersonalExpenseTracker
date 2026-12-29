package com.expensetracker.report.application.exception;

/** The selected family or nested pot is missing or inaccessible. */
public final class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException() {
        super("Report resource not found");
    }
}
