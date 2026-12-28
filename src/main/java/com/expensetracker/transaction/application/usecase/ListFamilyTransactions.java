package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.model.FamilyTransactionResult;
import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;

import java.util.Objects;
import java.util.UUID;

public final class ListFamilyTransactions implements ListFamilyTransactionsUseCase {
    private final FamilyTransactionAccess access;
    private final TransactionRepository repository;
    private final OwnedCategoryReader categories;

    public ListFamilyTransactions(FamilyTransactionAccess access, TransactionRepository repository,
            OwnedCategoryReader categories) {
        this.access = Objects.requireNonNull(access);
        this.repository = Objects.requireNonNull(repository);
        this.categories = Objects.requireNonNull(categories);
    }

    @Override
    public Page<FamilyTransactionResult> execute(UUID actor, UUID familyId, TransactionQuery query) {
        FamilyTransactions.requireRead(access, actor, familyId);
        if (query == null) throw new IllegalArgumentException("Transaction query is required");
        if (query.categoryId() != null) {
            FamilyTransactions.category(categories, familyId, query.categoryId());
        }
        var result = TransactionOperations.query(() -> repository.listFamily(familyId, query));
        return TransactionOperations.page(result, query,
                entry -> FamilyTransactions.ownedBy(entry, familyId), FamilyTransactionResult::from);
    }
}
