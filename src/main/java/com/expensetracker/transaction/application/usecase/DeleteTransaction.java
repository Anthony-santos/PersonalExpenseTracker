package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.port.TransactionRepository;

import java.util.Objects;
import java.util.UUID;

public final class DeleteTransaction implements DeleteTransactionUseCase {
    private final TransactionRepository repository;

    public DeleteTransaction(TransactionRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public void execute(UUID actor, UUID id) {
        PersonalTransactions.find(repository, actor, id);
        PersonalTransactions.write(() -> repository.deletePersonal(actor, id));
    }
}
