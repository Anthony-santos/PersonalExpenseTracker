package com.expensetracker.transaction.application.port;

import com.expensetracker.transaction.domain.Transaction.CategoryReference;

import java.util.Optional;
import java.util.UUID;

public interface OwnedCategoryReader {
    Optional<CategoryReference> findPersonal(UUID actor, UUID categoryId);

    Optional<CategoryReference> findFamily(UUID familyId, UUID categoryId);
}
