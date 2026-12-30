package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.FamilyTransactionResult;

import java.util.UUID;

public interface CreateFamilyTransactionUseCase {
    FamilyTransactionResult execute(UUID actor, UUID familyId, TransactionCommand command);
}
