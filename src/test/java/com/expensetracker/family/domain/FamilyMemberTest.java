package com.expensetracker.family.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FamilyMemberTest {
    private final UUID id = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();
    private final Instant start = Instant.EPOCH;
    private final Instant later = start.plusSeconds(60);
    private final FamilyGroup group = FamilyGroup.create(UUID.randomUUID(), "Home", UUID.randomUUID(), start);
    private final FamilyMember member = new FamilyMember(id, group.id(), user, FamilyRole.MEMBER, start, null);

    @Test
    void requiresAllIdentifiersRoleAndJoinTime() {
        UUID family = group.id();
        var role = FamilyRole.MEMBER;
        assertThrows(NullPointerException.class, () -> new FamilyMember(null, family, user, role, start, null));
        assertThrows(NullPointerException.class, () -> new FamilyMember(id, null, user, role, start, null));
        assertThrows(NullPointerException.class, () -> new FamilyMember(id, family, null, role, start, null));
        assertThrows(NullPointerException.class, () -> new FamilyMember(id, family, user, null, start, null));
        assertThrows(NullPointerException.class, () -> new FamilyMember(id, family, user, role, null, null));
    }

    @Test
    void departurePreservesHistoryAndOtherMemberships() {
        var other = FamilyGroup.create(UUID.randomUUID(), "Other", user, start);
        var owner = other.initialOwner(UUID.randomUUID());
        var departed = member.leave(group, later);
        assertEquals(new FamilyMember(id, group.id(), user, FamilyRole.MEMBER, start, later), departed);
        assertTrue(member.isActive());
        assertTrue(owner.isActive());
        assertFalse(departed.isActive());
        assertThrows(IllegalStateException.class, () -> departed.leave(group, later));
        assertThrows(IllegalArgumentException.class, () -> member.leave(other, later));
    }

    @Test
    void ownerMustTransferBeforeLeaving() {
        assertThrows(IllegalStateException.class, () -> group.initialOwner(id).leave(group, later));
        assertThrows(IllegalArgumentException.class,
                () -> new FamilyMember(id, group.id(), user, FamilyRole.OWNER, start, later));
    }

    @Test
    void departureRequiresAnActiveGroupAndValidTimestamp() {
        assertThrows(IllegalStateException.class, () -> member.leave(group.archive(start), later));
        assertThrows(IllegalArgumentException.class, () -> member.leave(group, start.minusSeconds(1)));
        assertThrows(NullPointerException.class, () -> member.leave(group, null));
    }
}
