package com.expensetracker.shared.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DateRangeTest {
    private final LocalDate day = LocalDate.of(2028, 2, 29);
    private final LocalDate before = day.minusDays(1);
    private final LocalDate after = day.plusDays(1);

    @Test
    void includesEndpointsAndInterior() {
        var range = new DateRange(before, after);
        assertTrue(range.contains(before));
        assertTrue(range.contains(day));
        assertTrue(range.contains(after));
        assertFalse(range.contains(after.plusDays(1)));
        assertFalse(range.contains(before.minusDays(1)));
    }

    @Test
    void sameDayIsValidButReversedDatesAreRejected() {
        assertTrue(new DateRange(day, day).contains(day));
        assertThrows(IllegalArgumentException.class, () -> new DateRange(after, before));
    }

    @Test
    void eitherOrBothBoundsMayBeAbsent() {
        assertTrue(new DateRange(null, day).contains(before));
        assertFalse(new DateRange(null, day).contains(after));
        assertTrue(new DateRange(day, null).contains(after));
        assertFalse(new DateRange(day, null).contains(before));
        var all = new DateRange(null, null);
        assertTrue(all.contains(LocalDate.MIN));
        assertTrue(all.contains(LocalDate.MAX));
        assertThrows(NullPointerException.class, () -> all.contains(null));
    }
}
