package com.expensetracker.transaction.application.port;

import java.util.UUID;

/** Resolve current membership on every operation within the caller's transaction. */
public interface FamilyTransactionAccess {
    enum Role { OWNER, MEMBER }

    void requireRead(UUID actor, UUID familyId);

    Role requireWrite(UUID actor, UUID familyId);
}
