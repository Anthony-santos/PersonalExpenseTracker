package com.expensetracker.transaction.application.usecase;

import java.util.UUID;

public interface DeleteTransactionUseCase {
    void execute(UUID actor, UUID id);
}
