package com.expensetracker.report.application.model;

import com.expensetracker.shared.domain.TransactionType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Total includes all qualifying activity. Only currently visible categories may appear in rows. */
public record CategoryReport(ReportMonth month, TransactionType type, BigDecimal total,
                             BigDecimal restrictedTotal, List<Category> visibleCategories) {
    public CategoryReport {
        Objects.requireNonNull(month);
        Objects.requireNonNull(type);
        total = ReportAmounts.nonnegative(total);
        restrictedTotal = ReportAmounts.nonnegative(restrictedTotal);
        if (restrictedTotal.compareTo(total) > 0
                || (type == TransactionType.INCOME && restrictedTotal.signum() != 0)) {
            throw new IllegalArgumentException("Invalid restricted expense subtotal");
        }
        visibleCategories = List.copyOf(visibleCategories);
    }

    public String currency() {
        return "BRL";
    }

    public record Category(UUID categoryId, String categoryName, BigDecimal amount) {
        public Category {
            Objects.requireNonNull(categoryId);
            Objects.requireNonNull(categoryName);
            amount = ReportAmounts.nonnegative(amount);
            if (amount.signum() == 0) throw new IllegalArgumentException("Empty category");
        }
    }
}
