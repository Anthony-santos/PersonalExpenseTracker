package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.FamilyTransactionResult;
import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.transaction.application.port.TransactionRepository;

import java.util.Objects;
import java.util.UUID;

public final class GetFamilyTransaction implements GetFamilyTransactionUseCase {
    private final FamilyTransactionAccess access;
    private final TransactionRepository repository;

    public GetFamilyTransaction(FamilyTransactionAccess access, TransactionRepository repository) {
        this.access = Objects.requireNonNull(access);
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public FamilyTransactionResult execute(UUID actor, UUID familyId, UUID id) {
        FamilyTransactions.requireRead(access, actor, familyId);
        return FamilyTransactionResult.from(FamilyTransactions.find(repository, familyId, id));
    }
}
