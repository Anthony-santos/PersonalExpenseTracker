package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListSavingPots implements ListSavingPotsUseCase {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;

    public ListSavingPots(FamilySavingPotAccess access, SavingPotRepository pots) {
        this.access = Objects.requireNonNull(access);
        this.pots = Objects.requireNonNull(pots);
    }

    @Override
    public List<SavingPotResult> execute(UUID actor, UUID familyId) {
        SavingPots.requireContext(actor, familyId);
        access.requireRead(actor, familyId);
        return SavingPots.call(() -> pots.list(familyId).stream()
                .filter(row -> familyId.equals(row.pot().familyGroupId()))
                .toList());
    }
}
