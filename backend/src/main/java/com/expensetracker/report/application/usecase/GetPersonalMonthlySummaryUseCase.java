package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.model.ReportMonth;

import java.util.UUID;

public interface GetPersonalMonthlySummaryUseCase {
    MonthlySummary execute(UUID actor, ReportMonth month);
}
