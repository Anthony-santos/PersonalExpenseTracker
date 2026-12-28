package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

import static com.expensetracker.family.application.exception.FamilyException.Reason.CONFLICT;

public final class AcceptFamilyInvitation implements AcceptFamilyInvitationUseCase {
    private final FamilyInvitationRepository invitations;
    private final FamilyMemberRepository members;
    private final Clock clock;

    public AcceptFamilyInvitation(FamilyInvitationRepository invitations,
                                  FamilyMemberRepository members,
                                  Clock clock) {
        this.invitations = Objects.requireNonNull(invitations);
        this.members = Objects.requireNonNull(members);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UUID actor, UUID invitationId) {
        var now = clock.instant();
        var received = InvitationAccess.pending(invitations, actor, invitationId, now);
        var group = received.group();
        if (FamilyAccess.query(() -> members.findActive(group.id(), actor)).isPresent()) {
            throw new FamilyException(CONFLICT);
        }
        var accepted = received.invitation().accept(group, now);
        var member = new FamilyMember(UUID.randomUUID(), group.id(), actor, FamilyRole.MEMBER, now, null);
        FamilyAccess.write(() -> {
            invitations.updatePending(accepted);
            members.insert(member);
        });
    }
}
