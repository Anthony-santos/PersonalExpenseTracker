package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.domain.SavingPotMovement;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListSavingPotMovements implements ListSavingPotMovementsUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;

    public ListSavingPotMovements(FamilySavingPotAccess access, SavingPotRepository pots) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
    }

    @Override
    public List<SavingPotMovement> execute(UUID actor, UUID familyId, UUID potId) {
        SavingPots.requireContext(actor, familyId);
        access.requireRead(actor, familyId);
        SavingPots.find(pots, familyId, potId);
        return SavingPots.call(() -> pots.history(familyId, potId).stream()
                .filter(movement -> potId.equals(movement.savingPotId())).toList());
    }
}
