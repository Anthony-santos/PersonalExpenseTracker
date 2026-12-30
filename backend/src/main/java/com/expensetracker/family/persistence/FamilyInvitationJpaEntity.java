package com.expensetracker.family.persistence;

import com.expensetracker.family.domain.FamilyInvitation;
import com.expensetracker.family.domain.InvitationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "family_invitations")
public class FamilyInvitationJpaEntity {
    @Id
    UUID id;

    @Column(name = "family_group_id", nullable = false, updatable = false)
    UUID familyGroupId;

    @Column(name = "invited_user_id", nullable = false, updatable = false)
    UUID invitedUserId;

    @Column(name = "invited_by", nullable = false, updatable = false)
    UUID invitedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    InvitationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "responded_at")
    Instant respondedAt;

    protected FamilyInvitationJpaEntity() {}

    FamilyInvitationJpaEntity(FamilyInvitation value) {
        id = value.id();
        familyGroupId = value.familyGroupId();
        invitedUserId = value.invitedUserId();
        invitedBy = value.invitedBy();
        status = value.status();
        createdAt = value.createdAt();
        respondedAt = value.respondedAt();
    }

    FamilyInvitation toDomain() {
        return new FamilyInvitation(id, familyGroupId, invitedUserId, invitedBy, status, createdAt, respondedAt);
    }
}
