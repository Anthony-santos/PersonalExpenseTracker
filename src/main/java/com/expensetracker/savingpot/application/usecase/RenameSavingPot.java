package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class RenameSavingPot implements RenameSavingPotUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;
    private final Clock clock;

    public RenameSavingPot(FamilySavingPotAccess access, SavingPotRepository pots, Clock clock) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public SavingPotResult execute(UUID actor, UUID familyId, UUID potId, long version, String name) {
        var current = SavingPots.writable(access, pots, actor, familyId, potId, version);
        var renamed = current.rename(name, clock.instant());
        SavingPots.requireUnique(pots, renamed);
        return SavingPots.call(() -> new SavingPotResult(renamed, pots.update(renamed, version)));
    }
}
