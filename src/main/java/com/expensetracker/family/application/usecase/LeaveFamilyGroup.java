package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class LeaveFamilyGroup implements LeaveFamilyGroupUseCase {
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;
    private final Clock clock;

    public LeaveFamilyGroup(FamilyGroupRepository groups,
                            FamilyMemberRepository members,
                            Clock clock) {
        this.groups = Objects.requireNonNull(groups);
        this.members = Objects.requireNonNull(members);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UUID actor, UUID familyId) {
        var current = FamilyAccess.authorize(groups, actor, familyId, FamilyPermission.WRITE);
        FamilyAccess.endMembership(members, current.group(), current.member(), clock);
    }
}
