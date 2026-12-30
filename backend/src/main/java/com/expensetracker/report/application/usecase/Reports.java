package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.exception.ReportNotFoundException;
import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.model.CategoryReport;
import com.expensetracker.report.application.model.MonthlySummary;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.shared.domain.TransactionType;

import java.util.HashSet;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

final class Reports {
    private Reports() {}

    static void requireRead(FamilyReportAccess access, UUID actor, UUID familyId) {
        if (actor == null || familyId == null) throw new IllegalArgumentException("Actor and family required");
        access.requireRead(actor, familyId);
    }

    static void requireMonth(UUID actor, ReportMonth month) {
        if (actor == null || month == null) throw new IllegalArgumentException("Actor and month required");
    }

    static <T> T read(Supplier<T> operation) {
        try {
            return Objects.requireNonNull(operation.get());
        } catch (ReportNotFoundException missing) {
            throw missing;
        } catch (RuntimeException failure) {
            throw new ReportQueryException();
        }
    }

    static MonthlySummary monthly(ReportMonth month, MonthlySummary result) {
        if (!month.equals(result.month())) throw new ReportQueryException();
        return result;
    }

    static CategoryReport categories(ReportMonth month, TransactionType type, CategoryReport result) {
        if (!month.equals(result.month()) || result.type() != type) throw new ReportQueryException();
        var ids = new HashSet<UUID>();
        var accounted = result.restrictedTotal();
        for (var row : result.visibleCategories()) {
            if (!ids.add(row.categoryId())) throw new ReportQueryException();
            accounted = accounted.add(row.amount());
        }
        if (accounted.compareTo(result.total()) != 0) throw new ReportQueryException();
        return result;
    }
}
