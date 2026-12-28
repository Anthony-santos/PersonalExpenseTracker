package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.TransactionResult;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.domain.Transaction;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class CreateTransaction implements CreateTransactionUseCase {
    private final TransactionRepository repository;
    private final OwnedCategoryReader categories;
    private final Clock clock;

    public CreateTransaction(TransactionRepository repository, OwnedCategoryReader categories, Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.categories = Objects.requireNonNull(categories);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public TransactionResult execute(UUID actor, TransactionCommand command) {
        PersonalTransactions.requireActor(actor);
        if (command == null) throw new IllegalArgumentException("Transaction data is required");
        var category = PersonalTransactions.category(categories, actor, command.categoryId());
        var entry = Transaction.personal(UUID.randomUUID(), actor, category, command.description(),
                command.amount(), command.type(), command.date(), clock.instant());
        PersonalTransactions.write(() -> repository.insertPersonal(actor, entry));
        return TransactionResult.from(entry);
    }
}
