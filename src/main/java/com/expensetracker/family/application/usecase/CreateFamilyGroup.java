package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.domain.FamilyGroup;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class CreateFamilyGroup implements CreateFamilyGroupUseCase {
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;
    private final Clock clock;

    public CreateFamilyGroup(FamilyGroupRepository groups, FamilyMemberRepository members, Clock clock) {
        this.groups = Objects.requireNonNull(groups);
        this.members = Objects.requireNonNull(members);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public FamilyGroupResult execute(UUID actor, String name) {
        FamilyAccess.requireActor(actor);
        var group = FamilyGroup.create(UUID.randomUUID(), name, actor, clock.instant());
        var owner = group.initialOwner(UUID.randomUUID());
        FamilyAccess.write(() -> {
            groups.insert(group);
            members.insert(owner);
        });
        return FamilyGroupResult.from(group);
    }
}
