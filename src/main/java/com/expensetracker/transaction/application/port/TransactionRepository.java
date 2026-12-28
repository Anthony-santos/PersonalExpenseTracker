package com.expensetracker.transaction.application.port;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.domain.Transaction;

import java.util.Optional;
import java.util.UUID;

/** Scope personal operations to PERSONAL and actor, family operations to FAMILY and familyId.
 * Missing mutation targets must raise NOT_FOUND. Preserve original authorship on updates. */
public interface TransactionRepository {
    Optional<Transaction> findPersonal(UUID actor, UUID id);

    /** AND all filters for both count and rows. Apply the requested order then id ASC before paging. */
    Page<Transaction> listPersonal(UUID actor, TransactionQuery query);

    void insertPersonal(UUID actor, Transaction entry);

    void updatePersonal(UUID actor, Transaction entry);

    void deletePersonal(UUID actor, UUID id);

    Optional<Transaction> findFamily(UUID familyId, UUID id);

    /** Apply the same filters and stable ordering as listPersonal to the selected family only. */
    Page<Transaction> listFamily(UUID familyId, TransactionQuery query);

    void insertFamily(UUID familyId, Transaction entry);

    void updateFamily(UUID familyId, Transaction entry);

    void deleteFamily(UUID familyId, UUID id);
}
