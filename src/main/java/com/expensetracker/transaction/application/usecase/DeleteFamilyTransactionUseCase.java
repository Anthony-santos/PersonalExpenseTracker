package com.expensetracker.transaction.application.usecase;

import java.util.UUID;

public interface DeleteFamilyTransactionUseCase {
    void execute(UUID actor, UUID familyId, UUID id);
}
