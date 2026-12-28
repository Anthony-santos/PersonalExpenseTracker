package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.application.port.FamilyGroupRepository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListFamilyGroups implements ListFamilyGroupsUseCase {
    private final FamilyGroupRepository groups;

    public ListFamilyGroups(FamilyGroupRepository groups) {
        this.groups = Objects.requireNonNull(groups);
    }

    @Override
    public List<FamilyGroupResult> execute(UUID actor) {
        FamilyAccess.requireActor(actor);
        return FamilyAccess.query(() -> groups.listForMember(actor)).stream()
                .filter(row -> row.isCurrentFor(actor))
                .map(row -> FamilyGroupResult.from(row.group()))
                .toList();
    }
}
