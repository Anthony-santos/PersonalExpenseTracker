package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.application.model.MovementResult;

import java.math.BigDecimal;
import java.util.Optional;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class SetSavingPotBalance implements SetSavingPotBalanceUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;
    private final Clock clock;

    public SetSavingPotBalance(FamilySavingPotAccess access, SavingPotRepository pots, Clock clock) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Optional<MovementResult> execute(UUID actor, UUID familyId, UUID potId, long version,
            BigDecimal newBalance, String description) {
        var pot = SavingPots.writable(access, pots, actor, familyId, potId, version);
        return pot.setBalance(newBalance, description, actor, clock.instant(), UUID.randomUUID())
                .map(change -> SavingPots.call(() ->
                        new MovementResult(change.movement(), pots.changeBalance(change, version))));
    }
}
