package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.BalanceEvolution;
import com.expensetracker.shared.domain.DateRange;

import java.util.UUID;

public interface GetBalanceEvolutionUseCase {
    BalanceEvolution execute(UUID actor, UUID familyId, UUID potId, DateRange range);
}
