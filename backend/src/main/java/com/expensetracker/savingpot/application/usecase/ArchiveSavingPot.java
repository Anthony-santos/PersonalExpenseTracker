package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class ArchiveSavingPot implements ArchiveSavingPotUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;
    private final Clock clock;

    public ArchiveSavingPot(FamilySavingPotAccess access, SavingPotRepository pots, Clock clock) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UUID actor, UUID familyId, UUID potId, long version) {
        var current = SavingPots.writable(access, pots, actor, familyId, potId, version);
        var archived = current.archive(clock.instant());
        SavingPots.call(() -> pots.update(archived, version));
    }
}
