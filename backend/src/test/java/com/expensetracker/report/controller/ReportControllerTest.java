package com.expensetracker.report.controller;

import com.expensetracker.report.application.model.BalanceEvolution;
import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.usecase.GetBalanceEvolutionUseCase;
import com.expensetracker.report.application.usecase.GetFamilyByCategoryUseCase;
import com.expensetracker.report.application.usecase.GetPersonalExpensesByCategoryUseCase;
import com.expensetracker.report.application.usecase.GetPersonalMonthlySummaryUseCase;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.TransactionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportControllerTest {
    private final AuthenticatedUser actor = mock(AuthenticatedUser.class);
    private final GetPersonalMonthlySummaryUseCase monthly = mock(GetPersonalMonthlySummaryUseCase.class);
    private final GetBalanceEvolutionUseCase evolution = mock(GetBalanceEvolutionUseCase.class);
    private final GetPersonalExpensesByCategoryUseCase expenses = mock(GetPersonalExpensesByCategoryUseCase.class);
    private final ReportController controller = new ReportController(actor, monthly, expenses);

    @Test
    void restrictedSubtotalDoesNotCreateAnIdentifyingRowOrIncreaseTheTotal() {
        var id = UUID.randomUUID();
        when(actor.id()).thenReturn(id);
        var month = ReportController.month("2026-12");
        var amount = new BigDecimal("14.51");
        when(expenses.execute(id, month)).thenReturn(
                new CategoryReport(month, TransactionType.EXPENSE, amount, amount, List.of()));
        var response = controller.expenses("2026-12");
        assertEquals(amount, response.totalExpenses());
        assertEquals(amount, response.restrictedTotal());
        assertTrue(response.categories().isEmpty());
    }

    @Test
    void familyIncomeUsesAuthenticatedActorAndSelectedFamily() {
        var id = UUID.randomUUID();
        var family = UUID.randomUUID();
        when(actor.id()).thenReturn(id);
        var groups = mock(GetFamilyByCategoryUseCase.class);
        var reports = new FamilyReportController(actor, null, groups, null);
        var month = ReportController.month("2026-12");
        var row = new CategoryReport.Category(UUID.randomUUID(), "Salary", new BigDecimal("90.01"));
        when(groups.execute(id, family, month, TransactionType.INCOME)).thenReturn(
                new CategoryReport(month, TransactionType.INCOME, row.amount(), BigDecimal.ZERO, List.of(row)));
        var response = reports.income(family.toString(), "2026-12");
        assertEquals(row.amount(), response.totalIncome());
        assertEquals(List.of(row), response.categories());
    }

    @Test
    void withdrawalPreservesSignAndForwardsBothParentIdsAndOpenRange() {
        var id = UUID.randomUUID();
        var family = UUID.randomUUID();
        var pot = UUID.randomUUID();
        when(actor.id()).thenReturn(id);
        var range = new DateRange(null, LocalDate.of(2026, 12, 31));
        var point = new BalanceEvolution.Point(Instant.EPOCH, BigDecimal.TEN, BigDecimal.ONE);
        when(evolution.execute(id, family, pot, range)).thenReturn(
                new BalanceEvolution(BigDecimal.ZERO, BigDecimal.valueOf(9), List.of(point)));
        var response = new BalanceEvolutionController(actor, evolution)
                .history(family.toString(), pot.toString(), null, "2026-12-31");
        assertEquals(new BigDecimal("-9.00"), response.points().getFirst().amountChanged());
        assertEquals(new BigDecimal("9.00"), response.totalWithdrawals());
    }

    @Test
    void requiresStrictCalendarMonth() {
        for (String value : new String[]{null, "", "2026-1", "2026-00", "2026-13", "2026-03-01"}) {
            assertThrows(IllegalArgumentException.class, () -> controller.monthly(value));
        }
        verifyNoInteractions(monthly);
    }

    @Test
    void serializableSummaryIncludesDerivedBalanceAndCurrency() {
        var id = UUID.randomUUID();
        when(actor.id()).thenReturn(id);
        var month = ReportController.month("2026-12");
        when(monthly.execute(id, month)).thenReturn(new MonthlySummary(month, BigDecimal.ONE, BigDecimal.TEN));
        var result = controller.monthly("2026-12");
        assertEquals("2026-12", result.month());
        assertEquals("BRL", result.currency());
        assertEquals(new BigDecimal("-9.00"), result.balance());
    }

    @Test
    void rejectsImpossibleAndReversedRanges() {
        var controller = new BalanceEvolutionController(actor, evolution);
        String id = UUID.randomUUID().toString();
        assertThrows(IllegalArgumentException.class, () -> controller.history(id, id, "2026-02-29", null));
        assertThrows(IllegalArgumentException.class, () -> controller.history(id, id, "2026-03-01", "2026-02-28"));
        verifyNoInteractions(evolution);
    }
}
