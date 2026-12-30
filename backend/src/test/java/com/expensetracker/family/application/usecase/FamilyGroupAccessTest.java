package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.family.application.exception.FamilyException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilyGroupAccessTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Instant now = Instant.EPOCH.plusSeconds(30);
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final FamilyGroup group = FamilyGroup.create(id, "Home", UUID.randomUUID(), Instant.EPOCH);
    private final FamilyMember owner = member(id, actor, FamilyRole.OWNER);
    private final FamilyMember regular = member(id, actor, FamilyRole.MEMBER);
    private final FamilyGroupRepository groups = mock(FamilyGroupRepository.class);
    private final FamilyInvitationRepository invitations = mock(FamilyInvitationRepository.class);
    private final ListFamilyGroups list = new ListFamilyGroups(groups);
    private final GetFamilyGroup get = new GetFamilyGroup(groups);
    private final UpdateFamilyGroup update = new UpdateFamilyGroup(groups, clock);
    private final ArchiveFamilyGroup archive = new ArchiveFamilyGroup(groups, invitations, clock);

    private FamilyMember member(UUID familyId, UUID user, FamilyRole role) {
        return new FamilyMember(UUID.randomUUID(), familyId, user, role, Instant.EPOCH, null);
    }

    private void current(FamilyGroup family, FamilyMember membership) {
        when(groups.findForMember(actor, id)).thenReturn(Optional.of(new FamilyMembership(family, membership)));
    }

    @Test
    void listsOnlyCurrentMembershipsIncludingArchivedGroups() {
        var other = FamilyGroup.create(UUID.randomUUID(), "Other", actor, Instant.EPOCH);
        var archived = other.archive(now);
        when(groups.listForMember(actor)).thenReturn(List.of(
                new FamilyMembership(group, regular),
                new FamilyMembership(archived, other.initialOwner(UUID.randomUUID())),
                new FamilyMembership(group, regular.leave(group, now)),
                new FamilyMembership(group, group.initialOwner(UUID.randomUUID())),
                new FamilyMembership(other, owner)));
        var result = list.execute(actor);
        assertEquals(List.of(FamilyGroupResult.from(group), FamilyGroupResult.from(archived)), result);
        assertThrows(UnsupportedOperationException.class, result::clear);
        verify(groups).listForMember(actor);
    }

    @Test
    void returnsEmptyListWithoutMemberships() {
        when(groups.listForMember(actor)).thenReturn(List.of());
        assertTrue(list.execute(actor).isEmpty());
    }

    @Test
    void requiresActorAndRequestedId() {
        assertThrows(IllegalArgumentException.class, () -> list.execute(null));
        assertThrows(IllegalArgumentException.class, () -> get.execute(actor, null));
        assertThrows(IllegalArgumentException.class, () -> update.execute(null, id, "New"));
        assertThrows(IllegalArgumentException.class, () -> archive.execute(actor, null));
        verifyNoInteractions(groups, invitations);
    }

    @Test
    void missingAndInaccessibleGroupsAreIndistinguishable() {
        var other = FamilyGroup.create(UUID.randomUUID(), "Other", actor, Instant.EPOCH);
        when(groups.findForMember(actor, id)).thenReturn(Optional.empty());
        assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> get.execute(actor, id)).reason());
        current(other, other.initialOwner(UUID.randomUUID()));
        assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> get.execute(actor, id)).reason());
        current(group, group.initialOwner(UUID.randomUUID()));
        assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> archive.execute(actor, id)).reason());
        current(group, regular.leave(group, now));
        assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> update.execute(actor, id, "X")).reason());
        verify(groups, never()).update(any());
        verifyNoInteractions(invitations);
    }

    @Test
    void memberCanReadButCannotRenameOrArchive() {
        current(group, regular);
        assertEquals(FamilyGroupResult.from(group), get.execute(actor, id));
        assertWritesDenied(INSUFFICIENT_PERMISSION);
    }

    @Test
    void archivedGroupRemainsReadableButRejectsRenameAndRepeatedArchive() {
        var archived = group.archive(now);
        current(archived, regular);
        assertEquals(FamilyGroupResult.from(archived), get.execute(actor, id));
        current(archived, owner);
        assertWritesDenied(ARCHIVED);
    }

    private void assertWritesDenied(FamilyException.Reason reason) {
        assertEquals(reason, assertThrows(FamilyException.class, () -> update.execute(actor, id, "X")).reason());
        assertEquals(reason, assertThrows(FamilyException.class, () -> archive.execute(actor, id)).reason());
        verify(groups, never()).update(any());
        verifyNoInteractions(invitations);
    }

    @Test
    void currentOwnerCanRenameWithoutReplacingOriginalCreator() {
        current(group, owner);
        var result = update.execute(actor, id, "New");
        assertEquals(new FamilyGroupResult(id, "New", group.createdBy(), Instant.EPOCH, now, group.status()), result);
        verify(groups).update(group.rename("New", now));
    }

    @Test
    void invalidRenameDoesNotWrite() {
        current(group, owner);
        assertThrows(IllegalArgumentException.class, () -> update.execute(actor, id, " "));
        verify(groups, never()).update(any());
    }

    @Test
    void archiveCancelsOnlyPendingInvitationsForTheSelectedGroupBeforeFreezingIt() {
        current(group, owner);
        archive.execute(actor, id);
        var order = inOrder(groups, invitations);
        order.verify(groups).findForMember(actor, id);
        order.verify(invitations).cancelPending(id);
        order.verify(groups).update(group.archive(now));
        verifyNoMoreInteractions(groups, invitations);
    }

    @Test
    void cancellationFailureStopsArchiving() {
        current(group, owner);
        doThrow(new RuntimeException()).when(invitations).cancelPending(id);
        assertEquals(PERSISTENCE_FAILURE, assertThrows(FamilyException.class, () -> archive.execute(actor, id)).reason());
        verify(groups, never()).update(any());
    }

    @Test
    void archiveWriteConflictEscapesForOuterRollback() {
        current(group, owner);
        doThrow(new FamilyException(CONFLICT)).when(groups).update(any());
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> archive.execute(actor, id)).reason());
        verify(invitations).cancelPending(id);
    }

    @Test
    void timeBeforeLastUpdateIsAConflict() {
        current(group.rename("Later", now.plusSeconds(1)), owner);
        assertWritesDenied(CONFLICT);
    }

    @Test
    void readFailuresAreNotReportedAsMissingGroups() {
        when(groups.findForMember(actor, id)).thenThrow(new IllegalArgumentException());
        when(groups.listForMember(actor)).thenThrow(new IllegalArgumentException());
        assertEquals(PERSISTENCE_FAILURE, assertThrows(FamilyException.class, () -> get.execute(actor, id)).reason());
        assertEquals(PERSISTENCE_FAILURE, assertThrows(FamilyException.class, () -> list.execute(actor)).reason());
    }
}
