package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.exception.TransactionException;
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
        var result = PersonalTransactions.query(() -> repository.listPersonal(actor, query));
        // Never return a partial page or a count from a mismatched query.
        if (result.page() != query.page() || result.size() != query.size()
                || result.items().stream().anyMatch(entry ->
                        !PersonalTransactions.ownedBy(entry, actor) || !query.matches(entry))) {
            throw new TransactionException(TransactionException.Reason.PERSISTENCE_FAILURE);
        }
        for (int i = 1; i < result.items().size(); i++) {
            if (query.sort().compare(result.items().get(i - 1), result.items().get(i)) >= 0) {
                throw new TransactionException(TransactionException.Reason.PERSISTENCE_FAILURE);
            }
        }
        return new Page<>(result.items().stream().map(TransactionResult::from).toList(),
                result.page(), result.size(), result.totalElements());
    }
}
