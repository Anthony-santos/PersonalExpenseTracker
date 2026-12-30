package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.domain.Transaction;

import java.util.UUID;

import static com.expensetracker.transaction.application.usecase.TransactionOperations.query;

import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;

final class PersonalTransactions {
    private PersonalTransactions() {}

    static void requireActor(UUID actor) {
        if (actor == null) throw new IllegalArgumentException("Acting user is required");
    }

    static boolean ownedBy(Transaction entry, UUID actor) {
        return entry.scope() == FinancialScope.PERSONAL && actor.equals(entry.userId());
    }

    static Transaction find(TransactionRepository repository, UUID actor, UUID id) {
        requireActor(actor);
        if (id == null) throw new IllegalArgumentException("Transaction ID is required");
        return query(() -> repository.findPersonal(actor, id))
                .filter(entry -> id.equals(entry.id()) && ownedBy(entry, actor))
                .orElseThrow(() -> new TransactionException(NOT_FOUND));
    }

    static Transaction.CategoryReference category(OwnedCategoryReader reader, UUID actor, UUID id) {
        return query(() -> reader.findPersonal(actor, id))
                .filter(ref -> id.equals(ref.id()) && ref.scope() == FinancialScope.PERSONAL
                        && actor.equals(ref.ownerId()))
                .orElseThrow(() -> new TransactionException(NOT_FOUND));
    }
}
