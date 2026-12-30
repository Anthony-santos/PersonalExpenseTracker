package com.expensetracker.shared.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {
    @ParameterizedTest
    @ValueSource(strings = {"0.01", "1", "1.2", "1E+16", "99999999999999999.99"})
    void storesExactCents(String amount) {
        var input = new BigDecimal(amount);
        assertEquals(input.setScale(2), new Money(input).value());
    }

    @Test
    void equivalentAmountsHaveTheSameValueAndHash() {
        var one = new Money(BigDecimal.ONE);
        var cents = new Money(new BigDecimal("1.00"));
        assertEquals(one, cents);
        assertEquals(one.hashCode(), cents.hashCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-0.01", "0.001", "1.000", "100000000000000000.00", "1E+2147483647"})
    void rejectsInvalidAmountsWithoutRounding(String amount) {
        var input = new BigDecimal(amount);
        assertThrows(IllegalArgumentException.class, () -> new Money(input));
    }

    @Test
    void requiresAmount() {
        assertThrows(NullPointerException.class, () -> new Money(null));
    }
}
