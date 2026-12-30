package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;

import java.util.Objects;
import java.util.UUID;

public final class GetSavingPot implements GetSavingPotUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;

    public GetSavingPot(FamilySavingPotAccess access, SavingPotRepository pots) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
    }

    @Override
    public SavingPotResult execute(UUID actor, UUID familyId, UUID potId) {
        SavingPots.requireContext(actor, familyId);
        access.requireRead(actor, familyId);
        return SavingPots.find(pots, familyId, potId);
    }
}
