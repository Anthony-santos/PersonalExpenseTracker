package com.expensetracker.report.application.model;

import java.math.BigDecimal;
import java.util.Objects;

public record MonthlySummary(ReportMonth month, BigDecimal totalIncome, BigDecimal totalExpenses) {
    public MonthlySummary {
        Objects.requireNonNull(month);
        totalIncome = ReportAmounts.nonnegative(totalIncome);
        totalExpenses = ReportAmounts.nonnegative(totalExpenses);
    }

    public BigDecimal balance() {
        return totalIncome.subtract(totalExpenses);
    }

    public String currency() {
        return "BRL";
    }
}
