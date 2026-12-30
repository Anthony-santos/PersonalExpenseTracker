package com.expensetracker.report.application.model;

import com.expensetracker.shared.domain.TransactionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static java.math.BigDecimal.ZERO;
import static org.junit.jupiter.api.Assertions.*;

class ReportModelsTest {
    private final ReportMonth month = new ReportMonth(YearMonth.of(2024, 2));

    @Test
    void includesLeapDayAndExcludesNextMonth() {
        assertEquals(LocalDate.of(2024, 2, 1), month.startInclusive());
        assertEquals(LocalDate.of(2024, 2, 29), month.endExclusive().minusDays(1));
    }

    @Test
    void decemberEndsInNextYear() {
        assertEquals(LocalDate.of(2027, 1, 1), new ReportMonth(YearMonth.of(2026, 12)).endExclusive());
    }

    @Test
    void emptyReportsUseExactZeros() {
        var summary = new MonthlySummary(month, ZERO, ZERO);
        assertEquals("BRL", summary.currency());
        assertEquals(new BigDecimal("0.00"), summary.balance());
        var expenses = new CategoryReport(month, TransactionType.EXPENSE, ZERO, ZERO, List.of());
        assertEquals(new BigDecimal("0.00"), expenses.total());
        assertTrue(expenses.visibleCategories().isEmpty());
    }

    @Test
    void negativeNetIsExactEvenBeyondSingleTransactionPrecision() {
        var summary = new MonthlySummary(month, new BigDecimal("99999999999999999.99"),
                new BigDecimal("100000000000000000.00"));
        assertEquals(new BigDecimal("-0.01"), summary.balance());
    }

    @Test
    void rejectsNegativeGrossTotalsAndFractionalCents() {
        assertThrows(IllegalArgumentException.class, () -> new MonthlySummary(month, ZERO, new BigDecimal("-1")));
        assertThrows(ArithmeticException.class, () -> new MonthlySummary(month, new BigDecimal("1.001"), ZERO));
    }

    @Test
    void restrictedActivityNeedsNoIdentifyingRow() {
        var rows = new ArrayList<CategoryReport.Category>();
        var report = new CategoryReport(month, TransactionType.EXPENSE, BigDecimal.TEN, BigDecimal.TEN, rows);
        assertEquals(new BigDecimal("10.00"), report.restrictedTotal());
        rows.add(new CategoryReport.Category(UUID.randomUUID(), "Private", BigDecimal.ONE));
        assertEquals(new BigDecimal("10.00"), report.total());
        assertTrue(report.visibleCategories().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> report.visibleCategories().addAll(rows));
    }

    @Test
    void restrictedExpensesMustBePartOfTheExpenseTotal() {
        assertThrows(IllegalArgumentException.class, () -> new CategoryReport(
                month, TransactionType.EXPENSE, ZERO, BigDecimal.ONE, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CategoryReport(
                month, TransactionType.INCOME, BigDecimal.ONE, BigDecimal.ONE, List.of()));
    }

    @Test
    void archivedOverfundedGoalCanBeReportedSeparatelyFromActiveTotal() {
        var pot = new SavingPotReport.Pot(UUID.randomUUID(), "Trip", true, BigDecimal.TEN,
                new BigDecimal("5"), new BigDecimal("200"), ZERO);
        var report = new SavingPotReport(ZERO, List.of(pot));
        assertEquals(new BigDecimal("200.00"), report.pots().getFirst().progressPercentage());
        assertEquals(new BigDecimal("0.00"), report.totalActiveBalance());
    }

    @Test
    void missingGoalCannotHaveProgress() {
        assertThrows(IllegalArgumentException.class, () -> new SavingPotReport.Pot(
                UUID.randomUUID(), "Trip", false, ZERO, null, ZERO, null));
    }

    @Test
    void withdrawalHasSignedChangeAndPositiveMagnitude() {
        var point = new BalanceEvolution.Point(Instant.EPOCH, BigDecimal.TEN, BigDecimal.ONE);
        var evolution = new BalanceEvolution(ZERO, new BigDecimal("9"), List.of(point));
        assertEquals(new BigDecimal("-9.00"), evolution.points().getFirst().amountChanged());
        assertEquals(new BigDecimal("9.00"), evolution.totalWithdrawals());
    }
}
