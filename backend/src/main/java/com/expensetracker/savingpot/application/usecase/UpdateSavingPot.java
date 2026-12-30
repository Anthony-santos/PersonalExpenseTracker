package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.application.model.SavingPotResult;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class UpdateSavingPot implements UpdateSavingPotUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;
    private final Clock clock;

    public UpdateSavingPot(FamilySavingPotAccess access, SavingPotRepository pots, Clock clock) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public SavingPotResult execute(UUID actor, UUID familyId, UUID potId, long version,
            String name, boolean targetSpecified, BigDecimal targetAmount) {
        var current = SavingPots.writable(access, pots, actor, familyId, potId, version);
        if (!targetSpecified && (name == null || targetAmount != null)) {
            throw new IllegalArgumentException("Invalid pot changes");
        }
        var at = clock.instant();
        var named = name == null ? current : current.rename(name, at);
        var updated = targetSpecified ? named.withTarget(targetAmount, at) : named;
        if (name != null) SavingPots.requireUnique(pots, updated);
        return SavingPots.call(() -> new SavingPotResult(updated, pots.update(updated, version)));
    }
}
