package com.expensetracker.transaction.application.model;

import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.transaction.domain.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.PERSONAL;
import static com.expensetracker.shared.domain.TransactionType.*;
import static com.expensetracker.transaction.application.model.TransactionQuery.Sort.*;
import static org.junit.jupiter.api.Assertions.*;

class TransactionQueryTest {
    private final UUID actor = UUID.randomUUID();
    private final Transaction.CategoryReference category =
            new Transaction.CategoryReference(UUID.randomUUID(), PERSONAL, actor, EXPENSE);
    private final LocalDate day = LocalDate.of(2026, 12, 28);
    private final Transaction entry = Transaction.personal(new UUID(0, 0), actor, category, "Bus",
            new Money(BigDecimal.TEN), EXPENSE, day, Instant.EPOCH);

    @ParameterizedTest
    @CsvSource({"-1,20", "0,0", "0,-1", "1,101"})
    void rejectsInvalidPageOrSize(int page, int size) {
        assertThrows(IllegalArgumentException.class, () -> new TransactionQuery(null, null, null, page, size, null));
    }

    @Test
    void acceptsBothSizeLimits() {
        assertEquals(1, TransactionQuery.of(null, null, null, null, 1, null).size());
        assertEquals(100, TransactionQuery.of(null, null, null, null, 100, null).size());
    }

    @Test
    void appliesAllFiltersTogether() {
        var range = new DateRange(day, day);
        assertTrue(TransactionQuery.of(EXPENSE, category.id(), range, null, null, null).matches(entry));
        assertFalse(TransactionQuery.of(INCOME, category.id(), range, null, null, null).matches(entry));
        assertFalse(TransactionQuery.of(EXPENSE, UUID.randomUUID(), range, null, null, null).matches(entry));
        var past = new DateRange(null, day.minusDays(1));
        assertFalse(TransactionQuery.of(EXPENSE, category.id(), past, null, null, null).matches(entry));
    }

    @Test
    void ordersByTheRequestedFieldAndDirection() {
        var later = Transaction.personal(UUID.randomUUID(), actor, category, "Trip",
                new Money(BigDecimal.ONE), EXPENSE, day.plusDays(1), Instant.EPOCH);
        assertTrue(DATE_DESC.compare(entry, later) > 0);
        assertTrue(DATE_ASC.compare(entry, later) < 0);
        assertTrue(AMOUNT_DESC.compare(entry, later) < 0);
        assertTrue(AMOUNT_ASC.compare(entry, later) > 0);
    }

    @ParameterizedTest
    @EnumSource(TransactionQuery.Sort.class)
    void tiesUseAscendingUnsignedUuidRegardlessOfDirection(TransactionQuery.Sort sort) {
        var high = Transaction.personal(new UUID(Long.MIN_VALUE, 0), actor, category, "A",
                entry.amount(), EXPENSE, day, Instant.EPOCH);
        var low = Transaction.personal(new UUID(0, Long.MIN_VALUE), actor, category, "B",
                entry.amount(), EXPENSE, day, Instant.EPOCH);
        assertTrue(sort.compare(entry, low) < 0);
        assertTrue(sort.compare(low, high) < 0);
        assertEquals(0, sort.compare(entry, entry));
    }
}
