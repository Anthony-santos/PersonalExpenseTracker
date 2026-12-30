package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.report.application.port.ReportQuery;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersonalReportsTest {
    private final ReportQuery query = mock(ReportQuery.class);
    private final UUID actor = UUID.randomUUID();
    private final ReportMonth month = new ReportMonth(YearMonth.of(2026, 12));
    private final GetPersonalMonthlySummary summary = new GetPersonalMonthlySummary(query);
    private final GetPersonalExpensesByCategory expenses = new GetPersonalExpensesByCategory(query);

    @Test
    void overlappingActivityUsesOneConsolidatedQueryForActorOnly() {
        var result = new MonthlySummary(month, BigDecimal.ONE, BigDecimal.TEN);
        when(query.personalMonthly(actor, month)).thenReturn(result);
        assertEquals(new BigDecimal("-9.00"), summary.execute(actor, month).balance());
        verify(query).personalMonthly(actor, month);
        verifyNoMoreInteractions(query);
    }

    @Test
    void formerMemberSubtotalIsAlreadyIncludedAndHasNoRow() {
        var visible = new CategoryReport.Category(UUID.randomUUID(), "Food", BigDecimal.ONE);
        var result = new CategoryReport(month, TransactionType.EXPENSE, BigDecimal.TEN,
                new BigDecimal("9"), List.of(visible));
        when(query.personalExpensesByCategory(actor, month)).thenReturn(result);
        assertSame(result, expenses.execute(actor, month));
        verify(query).personalExpensesByCategory(actor, month);
        verifyNoMoreInteractions(query);
    }

    @Test
    void rejectsDuplicateRowsEvenIfTotalsReconcile() {
        var row = new CategoryReport.Category(UUID.randomUUID(), "Food", BigDecimal.ONE);
        when(query.personalExpensesByCategory(actor, month)).thenReturn(new CategoryReport(month,
                TransactionType.EXPENSE, BigDecimal.valueOf(2), BigDecimal.ZERO, List.of(row, row)));
        assertThrows(ReportQueryException.class, () -> expenses.execute(actor, month));
    }

    @Test
    void rejectsDoubleCountingRestrictedExpenses() {
        when(query.personalExpensesByCategory(actor, month)).thenReturn(new CategoryReport(month,
                TransactionType.EXPENSE, BigDecimal.valueOf(2), BigDecimal.ONE, List.of()));
        assertThrows(ReportQueryException.class, () -> expenses.execute(actor, month));
    }

    @Test
    void missingInputsNeverQuery() {
        assertThrows(IllegalArgumentException.class, () -> summary.execute(null, month));
        assertThrows(IllegalArgumentException.class, () -> expenses.execute(actor, null));
        verifyNoInteractions(query);
    }

    @Test
    void rejectsDifferentMonthAndSanitizesFailures() {
        when(query.personalMonthly(actor, month)).thenReturn(new MonthlySummary(
                new ReportMonth(month.month().minusMonths(1)), BigDecimal.ZERO, BigDecimal.ZERO))
                .thenThrow(new IllegalStateException("private"));
        assertThrows(ReportQueryException.class, () -> summary.execute(actor, month));
        var error = assertThrows(ReportQueryException.class, () -> summary.execute(actor, month));
        assertNull(error.getCause());
        assertFalse(error.getMessage().contains("private"));
    }
}
