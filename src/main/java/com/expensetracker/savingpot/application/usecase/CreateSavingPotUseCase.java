package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;

import java.math.BigDecimal;
import java.util.UUID;

public interface CreateSavingPotUseCase {
    SavingPotResult execute(UUID actor, UUID familyId,
            String name, BigDecimal initialBalance, BigDecimal targetAmount);
}
