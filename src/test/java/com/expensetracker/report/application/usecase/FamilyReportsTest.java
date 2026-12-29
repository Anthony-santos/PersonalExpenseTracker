package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.report.application.port.ReportQuery;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilyReportsTest {
    private final ReportQuery query = mock(ReportQuery.class);
    private final UUID actor = UUID.randomUUID();
    private final ReportMonth month = new ReportMonth(YearMonth.of(2026, 12));
    private final UUID family = UUID.randomUUID();
    private final FamilyReportAccess access = mock(FamilyReportAccess.class);
    private final GetFamilyMonthlySummary monthly = new GetFamilyMonthlySummary(access, query);
    private final GetFamilyByCategory categories = new GetFamilyByCategory(access, query);

    @Test
    void separatesTwoFamiliesAndNeverAddsPersonalTotals() {
        var other = UUID.randomUUID();
        when(query.familyMonthly(actor, family, month)).thenReturn(
                new MonthlySummary(month, BigDecimal.TEN, BigDecimal.ONE));
        when(query.familyMonthly(actor, other, month)).thenReturn(
                new MonthlySummary(month, BigDecimal.ZERO, BigDecimal.TEN));
        assertEquals(new BigDecimal("9.00"), monthly.execute(actor, family, month).balance());
        assertEquals(new BigDecimal("-10.00"), monthly.execute(actor, other, month).balance());
        var order = inOrder(access, query);
        order.verify(access).requireRead(actor, family);
        order.verify(query).familyMonthly(actor, family, month);
        order.verify(access).requireRead(actor, other);
        order.verify(query).familyMonthly(actor, other, month);
        verifyNoMoreInteractions(query);
    }

    @Test
    void returnsEachConsolidatedGroupOnceForBothTypes() {
        for (var type : TransactionType.values()) {
            var row = new CategoryReport.Category(UUID.randomUUID(), "Shared", BigDecimal.TEN);
            var report = new CategoryReport(month, type, BigDecimal.TEN, BigDecimal.ZERO, List.of(row));
            when(query.familyByCategory(actor, family, month, type)).thenReturn(report);
            assertSame(report, categories.execute(actor, family, month, type));
            verify(query).familyByCategory(actor, family, month, type);
        }
        verify(access, times(2)).requireRead(actor, family);
        verifyNoMoreInteractions(query);
    }

    @Test
    void deniesDepartedMembersBeforeAnyRead() {
        doThrow(new SecurityException()).when(access).requireRead(actor, family);
        assertThrows(SecurityException.class, () -> monthly.execute(actor, family, month));
        assertThrows(SecurityException.class, () -> categories.execute(actor, family, month, TransactionType.INCOME));
        verifyNoInteractions(query);
    }

    @Test
    void rejectsPersonalRestrictedSubtotalAndWrongType() {
        when(query.familyByCategory(actor, family, month, TransactionType.EXPENSE)).thenReturn(
                new CategoryReport(month, TransactionType.EXPENSE, BigDecimal.ONE, BigDecimal.ONE, List.of()),
                new CategoryReport(month, TransactionType.INCOME, BigDecimal.ZERO, BigDecimal.ZERO, List.of()));
        assertThrows(ReportQueryException.class, () -> categories.execute(actor, family, month, TransactionType.EXPENSE));
        assertThrows(ReportQueryException.class, () -> categories.execute(actor, family, month, TransactionType.EXPENSE));
    }

    @Test
    void rejectsIncompleteSelectionBeforeAccess() {
        assertThrows(IllegalArgumentException.class, () -> monthly.execute(actor, null, month));
        assertThrows(IllegalArgumentException.class, () -> categories.execute(actor, family, month, null));
        verifyNoInteractions(access, query);
    }
}
