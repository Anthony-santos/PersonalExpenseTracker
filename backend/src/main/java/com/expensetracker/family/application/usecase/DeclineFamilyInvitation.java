package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.port.FamilyInvitationRepository;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class DeclineFamilyInvitation implements DeclineFamilyInvitationUseCase {
    private final FamilyInvitationRepository invitations;
    private final Clock clock;

    public DeclineFamilyInvitation(FamilyInvitationRepository invitations,
                                   Clock clock) {
        this.invitations = Objects.requireNonNull(invitations);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(UUID actor, UUID invitationId) {
        var now = clock.instant();
        var received = InvitationAccess.pending(invitations, actor, invitationId, now);
        var declined = received.invitation().decline(received.group(), now);
        FamilyAccess.write(() -> invitations.updatePending(declined));
    }
}
