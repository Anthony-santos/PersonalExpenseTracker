package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.ReceivedInvitation;
import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.domain.FamilyGroupStatus;
import com.expensetracker.family.domain.InvitationStatus;

import java.time.Instant;
import java.util.UUID;

import static com.expensetracker.family.application.exception.FamilyException.Reason.*;

final class InvitationAccess {
    private InvitationAccess() {}

    static ReceivedInvitation pending(FamilyInvitationRepository invitations, UUID actor, UUID id, Instant now) {
        FamilyAccess.requireActor(actor);
        if (id == null) {
            throw new IllegalArgumentException("Invitation ID is required");
        }
        var received = FamilyAccess.query(() -> invitations.findReceived(actor, id))
                .filter(row -> row.invitation().id().equals(id) && row.invitation().invitedUserId().equals(actor)
                        && row.group().id().equals(row.invitation().familyGroupId()))
                .orElseThrow(() -> new FamilyException(NOT_FOUND));
        if (received.group().status() == FamilyGroupStatus.ARCHIVED) {
            throw new FamilyException(ARCHIVED);
        }
        if (received.invitation().status() != InvitationStatus.PENDING
                || now.isBefore(received.invitation().createdAt())) {
            throw new FamilyException(CONFLICT);
        }
        return received;
    }
}
