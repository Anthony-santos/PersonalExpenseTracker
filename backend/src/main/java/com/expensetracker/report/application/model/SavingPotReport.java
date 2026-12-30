package com.expensetracker.report.application.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Includes archived history. Only active pots contribute to the database total. */
public record SavingPotReport(BigDecimal totalActiveBalance, List<Pot> pots) {
    public SavingPotReport {
        totalActiveBalance = ReportAmounts.nonnegative(totalActiveBalance);
        pots = List.copyOf(pots);
    }

    public String currency() {
        return "BRL";
    }

    public record Pot(UUID potId, String name, boolean archived, BigDecimal currentBalance,
                      BigDecimal targetAmount, BigDecimal progressPercentage, BigDecimal remainingAmount) {
        public Pot {
            Objects.requireNonNull(potId);
            Objects.requireNonNull(name);
            currentBalance = ReportAmounts.nonnegative(currentBalance);
            if (targetAmount == null) {
                if (progressPercentage != null || remainingAmount != null) {
                    throw new IllegalArgumentException("Goal metrics require a target");
                }
            } else {
                targetAmount = ReportAmounts.nonnegative(targetAmount);
                if (targetAmount.signum() == 0) throw new IllegalArgumentException("Target must be positive");
                progressPercentage = ReportAmounts.nonnegative(progressPercentage);
                remainingAmount = ReportAmounts.nonnegative(remainingAmount);
            }
        }
    }
}
