package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.domain.SavingPotMovement;

import java.util.List;
import java.util.UUID;

public interface ListSavingPotMovementsUseCase {
    List<SavingPotMovement> execute(UUID actor, UUID familyId, UUID potId);
}
