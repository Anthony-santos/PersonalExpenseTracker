package com.expensetracker.family.controller;

import com.expensetracker.family.domain.FamilyInvitation;
import com.expensetracker.family.domain.InvitationStatus;

import java.time.Instant;
import java.util.UUID;

public record InvitationResponse(UUID id, UUID familyGroupId, UUID invitedUserId, UUID invitedBy,
                                 InvitationStatus status, Instant createdAt, Instant respondedAt) {
    static InvitationResponse from(FamilyInvitation invitation) {
        return new InvitationResponse(invitation.id(), invitation.familyGroupId(), invitation.invitedUserId(),
                invitation.invitedBy(), invitation.status(), invitation.createdAt(), invitation.respondedAt());
    }
}
