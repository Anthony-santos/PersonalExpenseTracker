package com.expensetracker.report.application.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class ReportAmounts {
    private ReportAmounts() {}

    // Aggregates can exceed the precision of a single stored amount.
    static BigDecimal nonnegative(BigDecimal amount) {
        if (amount.signum() < 0) throw new IllegalArgumentException("Negative total");
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
