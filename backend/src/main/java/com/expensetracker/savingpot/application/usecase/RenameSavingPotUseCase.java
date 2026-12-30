package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;

import java.util.UUID;

public interface RenameSavingPotUseCase {
    SavingPotResult execute(UUID actor, UUID familyId, UUID potId, long version, String name);
}
