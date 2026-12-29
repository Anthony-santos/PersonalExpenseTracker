package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.model.BalanceEvolution;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.report.application.port.ReportQuery;
import com.expensetracker.shared.domain.DateRange;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

public final class GetBalanceEvolution implements GetBalanceEvolutionUseCase {
    private final FamilyReportAccess access;
    private final ReportQuery query;

    public GetBalanceEvolution(FamilyReportAccess access, ReportQuery query) {
        this.access = Objects.requireNonNull(access);
        this.query = Objects.requireNonNull(query);
    }

    @Override
    public BalanceEvolution execute(UUID actor, UUID familyId, UUID potId, DateRange range) {
        if (potId == null || range == null) throw new IllegalArgumentException("Pot and date range required");
        Reports.requireRead(access, actor, familyId);
        var result = Reports.read(() -> query.balanceEvolution(actor, familyId, potId, range));
        var increases = BigDecimal.ZERO;
        var withdrawals = BigDecimal.ZERO;
        BalanceEvolution.Point previous = null;
        for (var point : result.points()) {
            if (!range.contains(point.changedAt().atOffset(ZoneOffset.UTC).toLocalDate())
                    || previous != null && (point.changedAt().isBefore(previous.changedAt())
                    || !point.previousBalance().equals(previous.newBalance()))) {
                throw new ReportQueryException();
            }
            var change = point.amountChanged();
            if (change.signum() > 0) increases = increases.add(change);
            else withdrawals = withdrawals.subtract(change);
            previous = point;
        }
        if (increases.compareTo(result.totalIncreases()) != 0
                || withdrawals.compareTo(result.totalWithdrawals()) != 0) {
            throw new ReportQueryException();
        }
        return result;
    }
}
