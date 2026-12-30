package com.expensetracker.report.controller;

import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.usecase.GetBalanceEvolutionUseCase;
import com.expensetracker.report.application.usecase.GetPersonalMonthlySummaryUseCase;
import com.expensetracker.shared.controller.AuthenticatedUser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportControllerTest {
    private final AuthenticatedUser actor = mock(AuthenticatedUser.class);
    private final GetPersonalMonthlySummaryUseCase monthly = mock(GetPersonalMonthlySummaryUseCase.class);
    private final GetBalanceEvolutionUseCase evolution = mock(GetBalanceEvolutionUseCase.class);
    private final ReportController controller = new ReportController(actor, monthly, null);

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
