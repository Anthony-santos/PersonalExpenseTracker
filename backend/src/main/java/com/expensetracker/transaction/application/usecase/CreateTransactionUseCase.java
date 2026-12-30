package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.TransactionResult;

import java.util.UUID;

public interface CreateTransactionUseCase {
    TransactionResult execute(UUID actor, TransactionCommand command);
}
