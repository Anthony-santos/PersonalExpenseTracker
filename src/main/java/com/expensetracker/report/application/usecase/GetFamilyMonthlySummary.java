package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.report.application.port.ReportQuery;

import java.util.Objects;
import java.util.UUID;

public final class GetFamilyMonthlySummary implements GetFamilyMonthlySummaryUseCase {
    private final FamilyReportAccess access;
    private final ReportQuery query;

    public GetFamilyMonthlySummary(FamilyReportAccess access, ReportQuery query) {
        this.access = Objects.requireNonNull(access);
        this.query = Objects.requireNonNull(query);
    }

    @Override
    public MonthlySummary execute(UUID actor, UUID familyId, ReportMonth month) {
        Reports.requireMonth(actor, month);
        Reports.requireRead(access, actor, familyId);
        return Reports.monthly(month, Reports.read(() -> query.familyMonthly(actor, familyId, month)));
    }
}
