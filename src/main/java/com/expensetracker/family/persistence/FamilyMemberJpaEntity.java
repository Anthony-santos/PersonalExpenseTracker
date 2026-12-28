package com.expensetracker.family.persistence;

import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "family_members")
public class FamilyMemberJpaEntity {
    @Id
    UUID id;

    @Column(name = "family_group_id", nullable = false, updatable = false)
    UUID familyGroupId;

    @Column(name = "user_id", nullable = false, updatable = false)
    UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 16)
    FamilyRole role;

    @Column(name = "joined_at", nullable = false, updatable = false)
    Instant joinedAt;

    @Column(name = "left_at")
    Instant leftAt;

    protected FamilyMemberJpaEntity() {}

    FamilyMemberJpaEntity(FamilyMember value) {
        id = value.id();
        familyGroupId = value.familyGroupId();
        userId = value.userId();
        role = value.role();
        joinedAt = value.joinedAt();
        leftAt = value.leftAt();
    }

    FamilyMember toDomain() {
        return new FamilyMember(id, familyGroupId, userId, role, joinedAt, leftAt);
    }
}
