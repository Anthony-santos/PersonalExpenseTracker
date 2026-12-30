package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.model.FamilyTransactionResult;

import java.util.UUID;

public interface ListFamilyTransactionsUseCase {
    Page<FamilyTransactionResult> execute(UUID actor, UUID familyId, TransactionQuery query);
}
