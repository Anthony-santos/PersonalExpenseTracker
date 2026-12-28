package com.expensetracker.category.application.port;

import java.util.UUID;

/** Require current access in the same transaction as the category operation. */
public interface FamilyCategoryAccess {
    void requireRead(UUID actor, UUID familyId);

    void requireWrite(UUID actor, UUID familyId);
}
