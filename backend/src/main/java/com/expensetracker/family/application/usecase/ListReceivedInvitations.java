package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.domain.FamilyInvitation;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListReceivedInvitations implements ListReceivedInvitationsUseCase {
    private final FamilyInvitationRepository invitations;

    public ListReceivedInvitations(FamilyInvitationRepository invitations) {
        this.invitations = Objects.requireNonNull(invitations);
    }

    @Override
    public List<FamilyInvitation> execute(UUID actor) {
        FamilyAccess.requireActor(actor);
        return FamilyAccess.query(() -> invitations.listReceived(actor)).stream()
                .filter(invitation -> actor.equals(invitation.invitedUserId()))
                .toList();
    }
}
