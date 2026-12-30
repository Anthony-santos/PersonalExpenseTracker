package com.expensetracker.shared.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** A positive BRL amount representable as NUMERIC(19,2). */
public record Money(BigDecimal value) {
    public Money {
        Objects.requireNonNull(value, "Amount is required");
        // Check magnitude before rescaling, including values with large positive exponents.
        if (value.signum() <= 0 || value.scale() > 2 || (long) value.precision() - value.scale() > 17) {
            throw new IllegalArgumentException("Expected a positive amount fitting NUMERIC(19,2)");
        }
        value = value.setScale(2);
    }
}
