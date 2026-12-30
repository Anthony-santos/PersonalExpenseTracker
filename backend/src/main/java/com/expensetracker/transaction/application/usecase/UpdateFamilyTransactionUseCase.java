package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.FamilyTransactionResult;

import java.util.UUID;

public interface UpdateFamilyTransactionUseCase {
    FamilyTransactionResult execute(UUID actor, UUID familyId, UUID id, TransactionCommand command);
}
