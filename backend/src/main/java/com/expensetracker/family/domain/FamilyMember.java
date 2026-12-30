package com.expensetracker.family.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record FamilyMember(UUID id, UUID familyGroupId, UUID userId, FamilyRole role,
                           Instant joinedAt, Instant leftAt) {
    public FamilyMember {
        Objects.requireNonNull(id, "Membership ID is required");
        Objects.requireNonNull(familyGroupId, "Family ID is required");
        Objects.requireNonNull(userId, "User ID is required");
        Objects.requireNonNull(role, "Role is required");
        Objects.requireNonNull(joinedAt, "Join time is required");
        if (leftAt != null && (leftAt.isBefore(joinedAt) || role == FamilyRole.OWNER)) {
            throw new IllegalArgumentException("Invalid membership departure");
        }
    }

    public boolean isActive() {
        return leftAt == null;
    }

    public FamilyMember leave(FamilyGroup family, Instant at) {
        family.requireActive(familyGroupId);
        if (!isActive()) {
            throw new IllegalStateException("Membership already ended");
        }
        if (role == FamilyRole.OWNER) {
            throw new IllegalStateException("Transfer ownership before leaving");
        }
        return new FamilyMember(id, familyGroupId, userId, role, joinedAt,
                Objects.requireNonNull(at, "Departure time is required"));
    }

    @Override
    public String toString() {
        return "FamilyMember[id=" + id + "]";
    }
}
