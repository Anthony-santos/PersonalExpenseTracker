package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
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

class FamilyMembershipUseCasesTest {
    private final FamilyGroupRepository groups = mock(FamilyGroupRepository.class);
    private final FamilyMemberRepository members = mock(FamilyMemberRepository.class);
    private final UUID id = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();
    private final Instant now = Instant.EPOCH.plusSeconds(20);
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final FamilyGroup group = FamilyGroup.create(id, "Home", actor, Instant.EPOCH);
    private final FamilyMember owner = group.initialOwner(UUID.randomUUID());
    private final FamilyMember member = new FamilyMember(UUID.randomUUID(), id, user, FamilyRole.MEMBER,
            Instant.EPOCH.plusSeconds(1), null);

    private void current(FamilyGroup family, FamilyMember active) {
        when(groups.findForMember(active.userId(), id)).thenReturn(Optional.of(new FamilyMembership(family, active)));
    }

    private final TransferFamilyOwnership transfer = new TransferFamilyOwnership(groups, members);
    private final RemoveFamilyMember remove = new RemoveFamilyMember(groups, members, clock);
    private final LeaveFamilyGroup leave = new LeaveFamilyGroup(groups, members, clock);
    private final ListFamilyMembers list = new ListFamilyMembers(groups, members);

    @Test
    void archivedRosterExcludesFormerAndUnrelatedMembers() {
        current(group.archive(now), owner);
        var foreign = new FamilyMember(UUID.randomUUID(), UUID.randomUUID(), user, FamilyRole.MEMBER, now, null);
        when(members.listActive(id)).thenReturn(List.of(owner, member.leave(group, now), foreign));
        assertEquals(List.of(owner), list.execute(actor, id));
    }

    @Test
    void removalRetainsJoinedTimeAndIdentity() {
        current(group, owner);
        when(members.findActive(id, user)).thenReturn(Optional.of(member));
        remove.execute(actor, id, user);
        verify(members).update(member.leave(group, now));
    }

    @Test
    void memberCanEndOnlyTheirOwnMembership() {
        current(group, member);
        leave.execute(user, id);
        verify(members).update(member.leave(group, now));
    }

    @Test
    void revokedMembershipPreventsReadingAndLeaving() {
        current(group, member.leave(group, now));
        assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> list.execute(user, id)).reason());
        assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> leave.execute(user, id)).reason());
        verifyNoInteractions(members);
    }

    @Test
    void transferPreservesBothMembershipsAndAllowsFormerOwnerToLeave() {
        current(group, owner);
        when(members.findActive(id, user)).thenReturn(Optional.of(member));
        transfer.execute(actor, id, user);
        var former = new FamilyMember(owner.id(), id, actor, FamilyRole.MEMBER, owner.joinedAt(), null);
        var successor = new FamilyMember(member.id(), id, user, FamilyRole.OWNER, member.joinedAt(), null);
        verify(members).transferOwnership(former, successor);
        current(group, former);
        leave.execute(actor, id);
        verify(members).update(former.leave(group, now));
    }

    @Test
    void ownerCannotLeaveRemoveSelfOrTransferToSelf() {
        current(group, owner);
        when(members.findActive(id, actor)).thenReturn(Optional.of(owner));
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> leave.execute(actor, id)).reason());
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> remove.execute(actor, id, actor)).reason());
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> transfer.execute(actor, id, actor)).reason());
        noWrites();
    }

    @Test
    void memberCannotRemoveOrTransfer() {
        current(group, member);
        assertEquals(INSUFFICIENT_PERMISSION,
                assertThrows(FamilyException.class, () -> remove.execute(user, id, actor)).reason());
        assertEquals(INSUFFICIENT_PERMISSION,
                assertThrows(FamilyException.class, () -> transfer.execute(user, id, actor)).reason());
        verifyNoInteractions(members);
    }

    @Test
    void archivedFamilyBlocksMembershipChanges() {
        current(group.archive(now), owner);
        current(group.archive(now), member);
        assertEquals(ARCHIVED, assertThrows(FamilyException.class, () -> remove.execute(actor, id, user)).reason());
        assertEquals(ARCHIVED, assertThrows(FamilyException.class, () -> transfer.execute(actor, id, user)).reason());
        assertEquals(ARCHIVED, assertThrows(FamilyException.class, () -> leave.execute(user, id)).reason());
        verifyNoInteractions(members);
    }

    @Test
    void rejectsAbsentDepartedOrForeignTargets() {
        current(group, owner);
        var foreign = new FamilyMember(UUID.randomUUID(), UUID.randomUUID(), user, FamilyRole.MEMBER, now, null);
        for (var target : List.of(Optional.<FamilyMember>empty(), Optional.of(member.leave(group, now)),
                Optional.of(foreign), Optional.of(owner))) {
            when(members.findActive(id, user)).thenReturn(target);
            assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> transfer.execute(actor, id, user)).reason());
            assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> remove.execute(actor, id, user)).reason());
        }
        noWrites();
    }

    private void noWrites() {
        verify(members, never()).transferOwnership(any(), any());
        verify(members, never()).update(any());
    }
}
