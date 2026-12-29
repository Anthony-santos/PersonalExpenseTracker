package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.report.application.port.ReportQuery;

import com.expensetracker.shared.domain.TransactionType;

import java.util.Objects;
import java.util.UUID;

public final class GetPersonalExpensesByCategory implements GetPersonalExpensesByCategoryUseCase {
    private final ReportQuery query;

    public GetPersonalExpensesByCategory(ReportQuery query) {
        this.query = Objects.requireNonNull(query);
    }

    @Override
    public CategoryReport execute(UUID actor, ReportMonth month) {
        Reports.requireMonth(actor, month);
        var result = Reports.read(() -> query.personalExpensesByCategory(actor, month));
        return Reports.categories(month, TransactionType.EXPENSE, result);
    }
}
