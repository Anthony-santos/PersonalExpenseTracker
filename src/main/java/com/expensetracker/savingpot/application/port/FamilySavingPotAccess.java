package com.expensetracker.savingpot.application.port;

import java.util.UUID;

public interface FamilySavingPotAccess {
    void requireRead(UUID actor, UUID familyId);

    void requireWrite(UUID actor, UUID familyId);
}
