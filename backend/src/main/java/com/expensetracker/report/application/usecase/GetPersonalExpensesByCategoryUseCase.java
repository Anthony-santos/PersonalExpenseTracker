package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.ReportMonth;

import java.util.UUID;

public interface GetPersonalExpensesByCategoryUseCase {
    CategoryReport execute(UUID actor, ReportMonth month);
}
