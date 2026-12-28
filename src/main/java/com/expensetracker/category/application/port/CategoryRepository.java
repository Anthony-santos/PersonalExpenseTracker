package com.expensetracker.category.application.port;

import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.TransactionType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * All operations must constrain scope to PERSONAL and owner to the acting user.
 * Translate concurrent name and reference conflicts to DUPLICATE_NAME and IN_USE.
 */
public interface CategoryRepository {
    Optional<Category> findPersonal(UUID actor, UUID categoryId);

    /** A null type includes both income and expense categories. */
    List<Category> listPersonal(UUID actor, TransactionType type);

    /** Compare trimmed, case-insensitive names within this owner and type, excluding the candidate itself. */
    boolean existsOtherPersonal(UUID actor, TransactionType type, String normalizedName, UUID candidateId);

    void insertPersonal(Category category);

    /** Match by both category ID and unchanged personal owner. */
    void updatePersonal(Category category);

    void deletePersonal(UUID actor, UUID categoryId);
}
