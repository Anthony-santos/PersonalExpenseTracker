package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.report.application.port.ReportQuery;

import java.util.Objects;
import java.util.UUID;

public final class GetPersonalMonthlySummary implements GetPersonalMonthlySummaryUseCase {
    private final ReportQuery query;

    public GetPersonalMonthlySummary(ReportQuery query) {
        this.query = Objects.requireNonNull(query);
    }

    @Override
    public MonthlySummary execute(UUID actor, ReportMonth month) {
        Reports.requireMonth(actor, month);
        return Reports.monthly(month, Reports.read(() -> query.personalMonthly(actor, month)));
    }
}
