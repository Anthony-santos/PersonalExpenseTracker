package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;

import java.util.UUID;

public interface GetSavingPotUseCase {
    SavingPotResult execute(UUID actor, UUID familyId, UUID potId);
}
