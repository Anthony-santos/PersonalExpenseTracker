package com.expensetracker.family.domain;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record FamilyGroup(UUID id, String name, UUID createdBy, Instant createdAt,
                          Instant updatedAt, FamilyGroupStatus status) {
    public FamilyGroup {
        Objects.requireNonNull(id, "Family ID is required");
        Objects.requireNonNull(createdBy, "Creator is required");
        Objects.requireNonNull(createdAt, "Creation time is required");
        Objects.requireNonNull(updatedAt, "Update time is required");
        Objects.requireNonNull(status, "Status is required");
        if (name == null || name.isBlank() || name.indexOf('\0') >= 0
                || !StandardCharsets.UTF_8.newEncoder().canEncode(name)) {
            throw new IllegalArgumentException("Family name must be valid nonblank text");
        }
        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("Update precedes creation");
        }
    }

    public static FamilyGroup create(UUID id, String name, UUID creator, Instant at) {
        return new FamilyGroup(id, name, creator, at, at, FamilyGroupStatus.ACTIVE);
    }

    public FamilyMember initialOwner(UUID membershipId) {
        requireActive();
        return new FamilyMember(membershipId, id, createdBy, FamilyRole.OWNER, createdAt, null);
    }

    public FamilyGroup rename(String newName, Instant at) {
        return update(newName, at, FamilyGroupStatus.ACTIVE);
    }

    public FamilyGroup archive(Instant at) {
        return update(name, at, FamilyGroupStatus.ARCHIVED);
    }

    private FamilyGroup update(String newName, Instant at, FamilyGroupStatus next) {
        requireActive();
        if (at.isBefore(updatedAt)) {
            throw new IllegalArgumentException("Update precedes the last change");
        }
        return new FamilyGroup(id, newName, createdBy, createdAt, at, next);
    }

    void requireActive() {
        if (status != FamilyGroupStatus.ACTIVE) {
            throw new IllegalStateException("Family is archived");
        }
    }

    void requireActive(UUID familyId) {
        if (!id.equals(familyId)) {
            throw new IllegalArgumentException("Family mismatch");
        }
        requireActive();
    }

    @Override
    public String toString() {
        return "FamilyGroup[id=" + id + "]";
    }
}
