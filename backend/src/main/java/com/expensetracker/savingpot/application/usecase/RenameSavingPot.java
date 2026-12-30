package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;

import java.time.Clock;
import java.util.UUID;

public final class RenameSavingPot implements RenameSavingPotUseCase {
    private final UpdateSavingPot update;

    public RenameSavingPot(FamilySavingPotAccess access, SavingPotRepository pots, Clock clock) {
        this.update = new UpdateSavingPot(access, pots, clock);
    }

    @Override
    public SavingPotResult execute(UUID actor, UUID familyId, UUID potId, long version, String name) {
        return update.execute(actor, familyId, potId, version, name, false, null);
    }
}
