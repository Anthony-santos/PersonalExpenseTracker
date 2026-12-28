package com.expensetracker.family.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FamilyInvitationTest {
    private final UUID id = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();
    private final Instant start = Instant.EPOCH;
    private final Instant later = start.plusSeconds(60);
    private final FamilyGroup group = FamilyGroup.create(UUID.randomUUID(), "Home", UUID.randomUUID(), start);
    private final UUID inviter = group.createdBy();
    private final FamilyInvitation pending = FamilyInvitation.invite(id, group, user, inviter, start);

    @Test
    void requiresIdentifiersStatusAndCreationTime() {
        assertThrows(NullPointerException.class, () -> FamilyInvitation.invite(null, group, user, inviter, start));
        assertThrows(NullPointerException.class, () -> FamilyInvitation.invite(id, null, user, inviter, start));
        assertThrows(NullPointerException.class, () -> FamilyInvitation.invite(id, group, null, inviter, start));
        assertThrows(NullPointerException.class, () -> FamilyInvitation.invite(id, group, user, null, start));
        assertThrows(NullPointerException.class, () -> FamilyInvitation.invite(id, group, user, inviter, null));
        assertThrows(NullPointerException.class,
                () -> new FamilyInvitation(id, group.id(), user, inviter, null, start, null));
        assertThrows(NullPointerException.class,
                () -> new FamilyInvitation(id, null, user, inviter, InvitationStatus.PENDING, start, null));
    }

    @ParameterizedTest
    @EnumSource(value = InvitationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "PENDING")
    void onlyPendingInvitationsCanTransition(InvitationStatus status) {
        var closed = switch (status) {
            case ACCEPTED -> pending.accept(group, later);
            case DECLINED -> pending.decline(group, later);
            case CANCELLED -> pending.cancel(group);
            case PENDING -> throw new AssertionError();
        };
        assertEquals(InvitationStatus.PENDING, pending.status());
        assertNull(pending.respondedAt());
        assertEquals(new FamilyInvitation(id, group.id(), user, inviter, status, start,
                status == InvitationStatus.CANCELLED ? null : later), closed);
        assertThrows(IllegalStateException.class, () -> closed.accept(group, later));
        assertThrows(IllegalStateException.class, () -> closed.decline(group, later));
        assertThrows(IllegalStateException.class, () -> closed.cancel(group));
    }

    @Test
    void rejectsChangesForWrongOrArchivedFamily() {
        var archived = group.archive(start);
        var other = FamilyGroup.create(UUID.randomUUID(), "Other", inviter, start);
        assertThrows(IllegalArgumentException.class, () -> pending.accept(other, later));
        assertThrows(IllegalStateException.class, () -> FamilyInvitation.invite(id, archived, user, inviter, later));
        assertThrows(IllegalStateException.class, () -> pending.accept(archived, later));
        assertThrows(IllegalStateException.class, () -> pending.decline(archived, later));
        assertThrows(IllegalStateException.class, () -> pending.cancel(archived));
    }

    @Test
    void enforcesResponseAndCreationChronology() {
        var before = start.minusSeconds(1);
        assertThrows(IllegalArgumentException.class, () -> FamilyInvitation.invite(id, group, user, inviter, before));
        assertThrows(IllegalArgumentException.class, () -> pending.accept(group, before));
        assertThrows(IllegalArgumentException.class, () -> pending.decline(group, null));
        assertThrows(IllegalArgumentException.class,
                () -> new FamilyInvitation(id, group.id(), user, inviter, InvitationStatus.PENDING, start, later));
    }
}
