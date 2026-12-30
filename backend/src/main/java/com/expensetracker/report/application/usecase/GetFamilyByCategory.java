package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.report.application.port.ReportQuery;
import com.expensetracker.shared.domain.TransactionType;

import java.util.Objects;
import java.util.UUID;

public final class GetFamilyByCategory implements GetFamilyByCategoryUseCase {
    private final FamilyReportAccess access;
    private final ReportQuery query;

    public GetFamilyByCategory(FamilyReportAccess access, ReportQuery query) {
        this.access = Objects.requireNonNull(access);
        this.query = Objects.requireNonNull(query);
    }

    @Override
    public CategoryReport execute(UUID actor, UUID familyId, ReportMonth month, TransactionType type) {
        Reports.requireMonth(actor, month);
        if (type == null) throw new IllegalArgumentException("Transaction type required");
        Reports.requireRead(access, actor, familyId);
        var result = Reports.read(() -> query.familyByCategory(actor, familyId, month, type));
        if (result.restrictedTotal().signum() != 0) throw new ReportQueryException();
        return Reports.categories(month, type, result);
    }
}
