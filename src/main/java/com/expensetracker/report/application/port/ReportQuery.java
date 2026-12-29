package com.expensetracker.report.application.port;

import com.expensetracker.report.application.model.BalanceEvolution;
import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.report.application.model.SavingPotReport;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.TransactionType;

import java.util.UUID;

/**
 * Database aggregates in BRL. Empty selections yield zero totals and empty lists.
 * Personal queries count owned personal and self-authored family entries once.
 * Family queries require current membership and select only that family's data.
 * Order visible categories by amount descending then category ID ascending.
 */
public interface ReportQuery {
    MonthlySummary personalMonthly(UUID actorId, ReportMonth month);

    /** Combine authored expenses from departed families into restrictedTotal without identifying rows. */
    CategoryReport personalExpensesByCategory(UUID actorId, ReportMonth month);

    MonthlySummary familyMonthly(UUID actorId, UUID familyId, ReportMonth month);

    /** Family reports return zero for restrictedTotal. */
    CategoryReport familyByCategory(UUID actorId, UUID familyId, ReportMonth month, TransactionType type);

    SavingPotReport familySavingPots(UUID actorId, UUID familyId);

    /**
     * Match both family and pot. Include archived history and apply inclusive UTC date bounds.
     * @throws com.expensetracker.report.application.exception.ReportNotFoundException
     *         if the pot is missing or outside the family, distinct from an empty range
     */
    BalanceEvolution balanceEvolution(UUID actorId, UUID familyId, UUID potId, DateRange range);
}
