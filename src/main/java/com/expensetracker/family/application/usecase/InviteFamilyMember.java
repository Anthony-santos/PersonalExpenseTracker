package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.application.port.RegisteredUserReader;
import com.expensetracker.family.domain.FamilyInvitation;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

import static com.expensetracker.family.application.exception.FamilyException.Reason.CONFLICT;
import static com.expensetracker.family.application.exception.FamilyException.Reason.NOT_FOUND;

public final class InviteFamilyMember implements InviteFamilyMemberUseCase {
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;
    private final FamilyInvitationRepository invitations;
    private final RegisteredUserReader users;
    private final Clock clock;

    public InviteFamilyMember(FamilyGroupRepository groups,
                              FamilyMemberRepository members,
                              FamilyInvitationRepository invitations,
                              RegisteredUserReader users,
                              Clock clock) {
        this.groups = Objects.requireNonNull(groups);
        this.members = Objects.requireNonNull(members);
        this.invitations = Objects.requireNonNull(invitations);
        this.users = Objects.requireNonNull(users);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public FamilyInvitation execute(UUID actor, UUID familyId, UUID invitee) {
        FamilyAccess.requireTarget(invitee);
        var group = FamilyAccess.writableByOwner(groups, actor, familyId);
        if (!FamilyAccess.query(() -> users.exists(invitee))) {
            throw new FamilyException(NOT_FOUND);
        }
        if (actor.equals(invitee) || FamilyAccess.query(() -> members.findActive(familyId, invitee)).isPresent()
                || FamilyAccess.query(() -> invitations.existsPending(familyId, invitee))) {
            throw new FamilyException(CONFLICT);
        }
        var invitation = FamilyInvitation.invite(UUID.randomUUID(), group, invitee, actor,
                FamilyAccess.changeTime(group, clock));
        FamilyAccess.write(() -> invitations.insert(invitation));
        return invitation;
    }
}
