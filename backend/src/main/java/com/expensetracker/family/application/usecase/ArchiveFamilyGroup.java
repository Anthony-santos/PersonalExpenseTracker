package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyInvitationRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class ArchiveFamilyGroup implements ArchiveFamilyGroupUseCase {
    private final FamilyGroupRepository groups;
    private final FamilyInvitationRepository invitations;
    private final Clock clock;

    public ArchiveFamilyGroup(FamilyGroupRepository groups, FamilyInvitationRepository invitations, Clock clock) {
        this.groups = Objects.requireNonNull(groups);
        this.invitations = Objects.requireNonNull(invitations);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UUID actor, UUID familyId) {
        var group = FamilyAccess.writableByOwner(groups, actor, familyId);
        var archived = group.archive(FamilyAccess.changeTime(group, clock));
        FamilyAccess.write(() -> {
            invitations.cancelPending(familyId);
            groups.update(archived);
        });
    }
}
