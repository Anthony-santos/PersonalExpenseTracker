package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.domain.SavingPot;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class CreateSavingPot implements CreateSavingPotUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;
    private final Clock clock;

    public CreateSavingPot(FamilySavingPotAccess access, SavingPotRepository pots, Clock clock) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public SavingPotResult execute(UUID actor, UUID familyId,
            String name, BigDecimal initialBalance, BigDecimal targetAmount) {
        SavingPots.requireContext(actor, familyId);
        access.requireWrite(actor, familyId);
        if (initialBalance == null) throw new IllegalArgumentException("Initial balance is required");
        var opening = SavingPot.open(UUID.randomUUID(), familyId, name, initialBalance, targetAmount,
                actor, clock.instant(), UUID.randomUUID());
        SavingPots.requireUnique(pots, opening.pot());
        return SavingPots.call(() -> new SavingPotResult(opening.pot(), pots.insert(opening)));
    }
}
