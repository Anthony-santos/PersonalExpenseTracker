package com.expensetracker.transaction.application.usecase;

import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.FamilyTransactionResult;
import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class UpdateFamilyTransaction implements UpdateFamilyTransactionUseCase {
    private final FamilyTransactionAccess access;
    private final TransactionRepository repository;
    private final OwnedCategoryReader categories;
    private final Clock clock;

    public UpdateFamilyTransaction(FamilyTransactionAccess access, TransactionRepository repository,
            OwnedCategoryReader categories, Clock clock) {
        this.access = Objects.requireNonNull(access);
        this.repository = Objects.requireNonNull(repository);
        this.categories = Objects.requireNonNull(categories);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public FamilyTransactionResult execute(UUID actor, UUID familyId, UUID id, TransactionCommand command) {
        var current = FamilyTransactions.editable(access, repository, actor, familyId, id);
        if (command == null) throw new IllegalArgumentException("Transaction data is required");
        var category = FamilyTransactions.category(categories, familyId, command.categoryId());
        var entry = current.update(category, command.description(),
                command.amount(), command.type(), command.date(), clock.instant());
        TransactionOperations.run(() -> repository.updateFamily(familyId, entry));
        return FamilyTransactionResult.from(entry);
    }
}
