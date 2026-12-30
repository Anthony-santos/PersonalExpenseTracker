package com.expensetracker.report.application.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

public record ReportMonth(YearMonth month) {
    public ReportMonth {
        Objects.requireNonNull(month);
    }

    public LocalDate startInclusive() {
        return month.atDay(1);
    }

    public LocalDate endExclusive() {
        return month.plusMonths(1).atDay(1);
    }
}
