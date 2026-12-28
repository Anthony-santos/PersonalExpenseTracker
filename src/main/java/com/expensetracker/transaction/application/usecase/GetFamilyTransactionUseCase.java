package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.FamilyTransactionResult;

import java.util.UUID;

public interface GetFamilyTransactionUseCase {
    FamilyTransactionResult execute(UUID actor, UUID familyId, UUID id);
}
