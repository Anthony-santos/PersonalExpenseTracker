package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.TransactionResult;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class UpdateTransaction implements UpdateTransactionUseCase {
    private final TransactionRepository repository;
    private final OwnedCategoryReader categories;
    private final Clock clock;

    public UpdateTransaction(TransactionRepository repository, OwnedCategoryReader categories, Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.categories = Objects.requireNonNull(categories);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public TransactionResult execute(UUID actor, UUID id, TransactionCommand command) {
        var current = PersonalTransactions.find(repository, actor, id);
        if (command == null) throw new IllegalArgumentException("Transaction data is required");
        var category = PersonalTransactions.category(categories, actor, command.categoryId());
        var entry = current.update(category, command.description(),
                command.amount(), command.type(), command.date(), clock.instant());
        PersonalTransactions.write(() -> repository.updatePersonal(actor, entry));
        return TransactionResult.from(entry);
    }
}
