package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;

import java.util.List;
import java.util.UUID;

public interface ListSavingPotsUseCase {
    List<SavingPotResult> execute(UUID actor, UUID familyId);
}
