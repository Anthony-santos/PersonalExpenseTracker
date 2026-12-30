package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.shared.domain.TransactionType;

import java.util.UUID;

public interface GetFamilyByCategoryUseCase {
    CategoryReport execute(UUID actor, UUID familyId, ReportMonth month, TransactionType type);
}
