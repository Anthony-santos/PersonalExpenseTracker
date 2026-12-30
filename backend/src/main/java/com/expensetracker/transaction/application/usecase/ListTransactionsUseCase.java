package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.model.TransactionResult;

import java.util.UUID;

public interface ListTransactionsUseCase {
    Page<TransactionResult> execute(UUID actor, TransactionQuery query);
}
