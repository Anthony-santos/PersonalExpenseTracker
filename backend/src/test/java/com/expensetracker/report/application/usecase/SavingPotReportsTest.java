package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.exception.ReportNotFoundException;
import com.expensetracker.report.application.model.BalanceEvolution;
import com.expensetracker.report.application.model.SavingPotReport;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.report.application.port.ReportQuery;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SavingPotReportsTest {
    private final ReportQuery query = mock(ReportQuery.class);
    private final UUID actor = UUID.randomUUID();

    private final UUID family = UUID.randomUUID();
    private final UUID pot = UUID.randomUUID();
    private final FamilyReportAccess access = mock(FamilyReportAccess.class);
    private final GetFamilySavingPots pots = new GetFamilySavingPots(access, query);
    private final GetBalanceEvolution history = new GetBalanceEvolution(access, query);
    private final DateRange range = new DateRange(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30));
    private final BalanceEvolution.Point increase = new BalanceEvolution.Point(
            Instant.parse("2026-06-01T00:00:00Z"), amount(100), amount(150));
    private final BalanceEvolution.Point withdrawal = new BalanceEvolution.Point(
            Instant.parse("2026-06-30T23:59:59Z"), amount(150), amount(120));

    private static BigDecimal amount(long value) {
        return BigDecimal.valueOf(value);
    }

    @Test
    void keepsArchivedHistoryAndUncappedProgressWithoutAddingArchivedBalance() {
        var active = new SavingPotReport.Pot(pot, "Travel", false, amount(120), amount(100), amount(120), amount(0));
        var archived = new SavingPotReport.Pot(UUID.randomUUID(), "Old", true, amount(90), null, null, null);
        var result = new SavingPotReport(amount(120), List.of(active, archived));
        when(query.familySavingPots(actor, family)).thenReturn(result);
        assertSame(result, pots.execute(actor, family));
        verify(access).requireRead(actor, family);
        verify(query).familySavingPots(actor, family);
        verifyNoMoreInteractions(query);
    }

    @Test
    void rejectsInflatedTotalAndDuplicatePots() {
        var old = new SavingPotReport.Pot(pot, "Old", true, amount(90), null, null, null);
        when(query.familySavingPots(actor, family)).thenReturn(new SavingPotReport(amount(90), List.of(old)),
                new SavingPotReport(amount(0), List.of(old, old)));
        assertThrows(ReportQueryException.class, () -> pots.execute(actor, family));
        assertThrows(ReportQueryException.class, () -> pots.execute(actor, family));
    }

    @Test
    void reconcilesSignedChangesAtBothInclusiveUtcBounds() {
        var result = new BalanceEvolution(amount(50), amount(30), List.of(increase, withdrawal));
        when(query.balanceEvolution(actor, family, pot, range)).thenReturn(result);
        assertSame(result, history.execute(actor, family, pot, range));
        verify(access).requireRead(actor, family);
        verify(query).balanceEvolution(actor, family, pot, range);
        verifyNoMoreInteractions(query);
    }

    @Test
    void emptyHistoryDiffersFromPotOutsideFamily() {
        var open = new DateRange(null, null);
        var empty = new BalanceEvolution(amount(0), amount(0), List.of());
        when(query.balanceEvolution(actor, family, pot, open)).thenReturn(empty)
                .thenThrow(new ReportNotFoundException());
        assertSame(empty, history.execute(actor, family, pot, open));
        assertThrows(ReportNotFoundException.class, () -> history.execute(actor, family, pot, open));
    }

    @Test
    void rejectsOutOfRangeHistory() {
        var later = new DateRange(range.endDate(), null);
        when(query.balanceEvolution(actor, family, pot, later)).thenReturn(
                new BalanceEvolution(amount(50), amount(0), List.of(increase)));
        assertThrows(ReportQueryException.class, () -> history.execute(actor, family, pot, later));
    }

    @Test
    void rejectsBrokenHistoryOrWrongTotals() {
        when(query.balanceEvolution(actor, family, pot, range)).thenReturn(
                new BalanceEvolution(amount(50), amount(30), List.of(withdrawal, increase)),
                new BalanceEvolution(amount(50), amount(0), List.of(increase, withdrawal)));
        assertThrows(ReportQueryException.class, () -> history.execute(actor, family, pot, range));
        assertThrows(ReportQueryException.class, () -> history.execute(actor, family, pot, range));
    }

    @Test
    void rejectsAccessBeforeReadingReserves() {
        doThrow(new ReportNotFoundException()).when(access).requireRead(actor, family);
        assertThrows(ReportNotFoundException.class, () -> pots.execute(actor, family));
        assertThrows(ReportNotFoundException.class, () -> history.execute(actor, family, pot, range));
        verifyNoInteractions(query);
    }
}
