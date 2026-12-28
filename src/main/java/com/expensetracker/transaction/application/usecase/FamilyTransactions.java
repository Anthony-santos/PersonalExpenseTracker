package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.domain.Transaction;

import java.util.UUID;

import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;
import static com.expensetracker.transaction.application.usecase.TransactionOperations.query;

final class FamilyTransactions {
    private FamilyTransactions() {}

    private static void requireContext(UUID actor, UUID familyId) {
        if (actor == null || familyId == null) throw new IllegalArgumentException("Actor and family are required");
    }

    static void requireRead(FamilyTransactionAccess access, UUID actor, UUID familyId) {
        requireContext(actor, familyId);
        TransactionOperations.run(() -> access.requireRead(actor, familyId));
    }

    static FamilyTransactionAccess.Role requireWrite(FamilyTransactionAccess access, UUID actor, UUID familyId) {
        requireContext(actor, familyId);
        return query(() -> access.requireWrite(actor, familyId));
    }

    static Transaction editable(FamilyTransactionAccess access, TransactionRepository repository,
                                UUID actor, UUID familyId, UUID id) {
        var role = requireWrite(access, actor, familyId);
        var current = find(repository, familyId, id);
        if (role != FamilyTransactionAccess.Role.OWNER && !actor.equals(current.createdBy())) {
            throw new TransactionException(INSUFFICIENT_PERMISSION);
        }
        return current;
    }

    static boolean ownedBy(Transaction entry, UUID familyId) {
        return entry.scope() == FinancialScope.FAMILY && familyId.equals(entry.familyGroupId());
    }

    static Transaction find(TransactionRepository repository, UUID familyId, UUID id) {
        if (id == null) throw new IllegalArgumentException("Transaction ID is required");
        return query(() -> repository.findFamily(familyId, id))
                .filter(entry -> id.equals(entry.id()) && ownedBy(entry, familyId))
                .orElseThrow(() -> new TransactionException(NOT_FOUND));
    }

    static Transaction.CategoryReference category(OwnedCategoryReader reader, UUID familyId, UUID id) {
        return query(() -> reader.findFamily(familyId, id))
                .filter(ref -> id.equals(ref.id()) && ref.scope() == FinancialScope.FAMILY
                        && familyId.equals(ref.ownerId()))
                .orElseThrow(() -> new TransactionException(NOT_FOUND));
    }
}
