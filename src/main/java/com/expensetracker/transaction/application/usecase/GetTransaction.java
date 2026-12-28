package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionResult;
import com.expensetracker.transaction.application.port.TransactionRepository;

import java.util.Objects;
import java.util.UUID;

public final class GetTransaction implements GetTransactionUseCase {
    private final TransactionRepository repository;

    public GetTransaction(TransactionRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public TransactionResult execute(UUID actor, UUID id) {
        return TransactionResult.from(PersonalTransactions.find(repository, actor, id));
    }
}
