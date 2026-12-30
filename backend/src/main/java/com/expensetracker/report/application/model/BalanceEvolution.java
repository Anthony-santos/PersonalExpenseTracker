package com.expensetracker.report.application.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Chronological points and positive magnitudes for increases and withdrawals. */
public record BalanceEvolution(BigDecimal totalIncreases, BigDecimal totalWithdrawals, List<Point> points) {
    public BalanceEvolution {
        totalIncreases = ReportAmounts.nonnegative(totalIncreases);
        totalWithdrawals = ReportAmounts.nonnegative(totalWithdrawals);
        points = List.copyOf(points);
    }

    public String currency() {
        return "BRL";
    }

    public record Point(Instant changedAt, BigDecimal previousBalance, BigDecimal newBalance) {
        public Point {
            Objects.requireNonNull(changedAt);
            previousBalance = ReportAmounts.nonnegative(previousBalance);
            newBalance = ReportAmounts.nonnegative(newBalance);
            if (previousBalance.equals(newBalance)) throw new IllegalArgumentException("Unchanged balance");
        }

        public BigDecimal amountChanged() {
            return newBalance.subtract(previousBalance);
        }
    }
}
