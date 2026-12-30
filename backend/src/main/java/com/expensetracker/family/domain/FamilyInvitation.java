package com.expensetracker.family.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record FamilyInvitation(UUID id, UUID familyGroupId, UUID invitedUserId, UUID invitedBy,
                               InvitationStatus status, Instant createdAt, Instant respondedAt) {
    public FamilyInvitation {
        Objects.requireNonNull(id, "Invitation ID is required");
        Objects.requireNonNull(familyGroupId, "Family ID is required");
        Objects.requireNonNull(invitedUserId, "Invitee is required");
        Objects.requireNonNull(invitedBy, "Inviter is required");
        Objects.requireNonNull(status, "Status is required");
        Objects.requireNonNull(createdAt, "Creation time is required");
        boolean answered = status == InvitationStatus.ACCEPTED || status == InvitationStatus.DECLINED;
        if (answered != (respondedAt != null) || (answered && respondedAt.isBefore(createdAt))) {
            throw new IllegalArgumentException("Invalid invitation response time");
        }
    }

    public static FamilyInvitation invite(UUID id, FamilyGroup family, UUID invitee, UUID inviter, Instant at) {
        family.requireActive();
        if (at.isBefore(family.createdAt())) {
            throw new IllegalArgumentException("Invitation precedes family creation");
        }
        return new FamilyInvitation(id, family.id(), invitee, inviter, InvitationStatus.PENDING, at, null);
    }

    public FamilyInvitation accept(FamilyGroup family, Instant at) {
        return transition(family, InvitationStatus.ACCEPTED, at);
    }

    public FamilyInvitation decline(FamilyGroup family, Instant at) {
        return transition(family, InvitationStatus.DECLINED, at);
    }

    public FamilyInvitation cancel(FamilyGroup family) {
        return transition(family, InvitationStatus.CANCELLED, null);
    }

    private FamilyInvitation transition(FamilyGroup family, InvitationStatus next, Instant responseTime) {
        family.requireActive(familyGroupId);
        if (status != InvitationStatus.PENDING) {
            throw new IllegalStateException("Invitation is no longer pending");
        }
        return new FamilyInvitation(id, familyGroupId, invitedUserId, invitedBy, next, createdAt, responseTime);
    }

    @Override
    public String toString() {
        return "FamilyInvitation[id=" + id + "]";
    }
}
