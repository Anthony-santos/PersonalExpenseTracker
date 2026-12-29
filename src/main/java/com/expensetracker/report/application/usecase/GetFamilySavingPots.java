package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.model.SavingPotReport;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.report.application.port.ReportQuery;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Objects;
import java.util.UUID;

public final class GetFamilySavingPots implements GetFamilySavingPotsUseCase {
    private final FamilyReportAccess access;
    private final ReportQuery query;

    public GetFamilySavingPots(FamilyReportAccess access, ReportQuery query) {
        this.access = Objects.requireNonNull(access);
        this.query = Objects.requireNonNull(query);
    }

    @Override
    public SavingPotReport execute(UUID actor, UUID familyId) {
        Reports.requireRead(access, actor, familyId);
        var result = Reports.read(() -> query.familySavingPots(actor, familyId));
        var ids = new HashSet<UUID>();
        var active = BigDecimal.ZERO;
        for (var pot : result.pots()) {
            if (!ids.add(pot.potId())) throw new ReportQueryException();
            if (!pot.archived()) active = active.add(pot.currentBalance());
        }
        if (active.compareTo(result.totalActiveBalance()) != 0) throw new ReportQueryException();
        return result;
    }
}
