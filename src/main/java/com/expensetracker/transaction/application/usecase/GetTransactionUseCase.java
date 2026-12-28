package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionResult;

import java.util.UUID;

public interface GetTransactionUseCase {
    TransactionResult execute(UUID actor, UUID id);
}
