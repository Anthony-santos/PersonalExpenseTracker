package com.expensetracker.savingpot.application.usecase;

import java.util.UUID;

public interface ArchiveSavingPotUseCase {
    void execute(UUID actor, UUID familyId, UUID potId, long version);
}
