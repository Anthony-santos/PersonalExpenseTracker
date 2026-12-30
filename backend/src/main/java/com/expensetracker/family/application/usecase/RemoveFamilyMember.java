package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class RemoveFamilyMember implements RemoveFamilyMemberUseCase {
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;
    private final Clock clock;

    public RemoveFamilyMember(FamilyGroupRepository groups,
                              FamilyMemberRepository members,
                              Clock clock) {
        this.groups = Objects.requireNonNull(groups);
        this.members = Objects.requireNonNull(members);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UUID actor, UUID familyId, UUID target) {
        var group = FamilyAccess.writableByOwner(groups, actor, familyId);
        var member = FamilyAccess.activeTarget(members, familyId, target);
        FamilyAccess.endMembership(members, group, member, clock);
    }
}
