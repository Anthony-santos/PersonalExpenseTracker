package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.application.port.FamilyGroupRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class UpdateFamilyGroup implements UpdateFamilyGroupUseCase {
    private final FamilyGroupRepository groups;
    private final Clock clock;

    public UpdateFamilyGroup(FamilyGroupRepository groups, Clock clock) {
        this.groups = Objects.requireNonNull(groups);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public FamilyGroupResult execute(UUID actor, UUID familyId, String name) {
        var group = FamilyAccess.writableByOwner(groups, actor, familyId);
        var updated = group.rename(name, FamilyAccess.changeTime(group, clock));
        FamilyAccess.write(() -> groups.update(updated));
        return FamilyGroupResult.from(updated);
    }
}
