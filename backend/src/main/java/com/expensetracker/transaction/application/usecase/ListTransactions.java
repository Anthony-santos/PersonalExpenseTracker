package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.model.TransactionResult;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;

import java.util.Objects;
import java.util.UUID;

public final class ListTransactions implements ListTransactionsUseCase {
    private final TransactionRepository repository;
    private final OwnedCategoryReader categories;

    public ListTransactions(TransactionRepository repository, OwnedCategoryReader categories) {
        this.repository = Objects.requireNonNull(repository);
        this.categories = Objects.requireNonNull(categories);
    }

    @Override
    public Page<TransactionResult> execute(UUID actor, TransactionQuery query) {
        PersonalTransactions.requireActor(actor);
        if (query == null) throw new IllegalArgumentException("Transaction query is required");
        if (query.categoryId() != null) {
            PersonalTransactions.category(categories, actor, query.categoryId());
        }
        var result = TransactionOperations.query(() -> repository.listPersonal(actor, query));
        return TransactionOperations.page(result, query,
                entry -> PersonalTransactions.ownedBy(entry, actor), TransactionResult::from);
    }
}
