package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.transaction.application.port.TransactionRepository;

import java.util.Objects;
import java.util.UUID;

public final class DeleteFamilyTransaction implements DeleteFamilyTransactionUseCase {
    private final FamilyTransactionAccess access;
    private final TransactionRepository repository;

    public DeleteFamilyTransaction(FamilyTransactionAccess access, TransactionRepository repository) {
        this.access = Objects.requireNonNull(access);
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public void execute(UUID actor, UUID familyId, UUID id) {
        FamilyTransactions.editable(access, repository, actor, familyId, id);
        TransactionOperations.run(() -> repository.deleteFamily(familyId, id));
    }
}
