package com.expensetracker.transaction.application.port;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.domain.Transaction;

import java.util.Optional;
import java.util.UUID;

/** Restrict every operation to PERSONAL and the actor. Missing mutation targets must raise NOT_FOUND. */
public interface TransactionRepository {
    Optional<Transaction> findPersonal(UUID actor, UUID id);

    /** AND all filters for both count and rows. Apply the requested order then id ASC before paging. */
    Page<Transaction> listPersonal(UUID actor, TransactionQuery query);

    void insertPersonal(UUID actor, Transaction entry);

    void updatePersonal(UUID actor, Transaction entry);

    void deletePersonal(UUID actor, UUID id);
}
