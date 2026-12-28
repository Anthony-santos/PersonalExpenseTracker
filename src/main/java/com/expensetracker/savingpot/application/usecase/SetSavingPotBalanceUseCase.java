package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.MovementResult;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface SetSavingPotBalanceUseCase {
    Optional<MovementResult> execute(UUID actor, UUID familyId, UUID potId, long version,
            BigDecimal newBalance, String description);
}
