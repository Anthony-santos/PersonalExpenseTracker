package com.expensetracker.shared.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Both bounds are inclusive. A null bound leaves that side open. */
public record DateRange(LocalDate startDate, LocalDate endDate) {
    public DateRange {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must not follow end date");
        }
    }

    public boolean contains(LocalDate date) {
        Objects.requireNonNull(date, "Date is required");
        return (startDate == null || !date.isBefore(startDate))
                && (endDate == null || !date.isAfter(endDate));
    }
}
