package com.expensetracker.report.application.usecase;

import com.expensetracker.report.application.model.SavingPotReport;

import java.util.UUID;

public interface GetFamilySavingPotsUseCase {
    SavingPotReport execute(UUID actor, UUID familyId);
}
