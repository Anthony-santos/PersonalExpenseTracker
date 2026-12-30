package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;

import java.math.BigDecimal;
import java.util.UUID;

public interface UpdateSavingPotUseCase {
    SavingPotResult execute(UUID actor, UUID familyId, UUID potId, long version,
            String name, boolean targetSpecified, BigDecimal targetAmount);
}
