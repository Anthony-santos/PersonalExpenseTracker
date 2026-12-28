package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.model.ReceivedInvitation;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.application.port.RegisteredUserReader;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyInvitation;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.family.application.exception.FamilyException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilyInvitationUseCasesTest {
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

    private final FamilyInvitationRepository invitations = mock(FamilyInvitationRepository.class);
    private final RegisteredUserReader users = mock(RegisteredUserReader.class);
    private final InviteFamilyMember invite = new InviteFamilyMember(groups, members, invitations, users, clock);
    private final AcceptFamilyInvitation accept = new AcceptFamilyInvitation(invitations, members, clock);
    private final DeclineFamilyInvitation decline = new DeclineFamilyInvitation(invitations, clock);
    private final UUID invitationId = UUID.randomUUID();
    private final FamilyInvitation pending = FamilyInvitation.invite(invitationId, group, user, actor, Instant.EPOCH);

    private void received(FamilyGroup family, FamilyInvitation invitation) {
        when(invitations.findReceived(user, invitationId))
                .thenReturn(Optional.of(new ReceivedInvitation(family, invitation)));
    }

    @Test
    void ownerInvitesRegisteredNonMember() {
        current(group, owner);
        when(users.exists(user)).thenReturn(true);
        var result = invite.execute(actor, id, user);
        assertEquals(FamilyInvitation.invite(result.id(), group, user, actor, now), result);
        verify(invitations).insert(result);
        verify(members, never()).insert(any());
    }

    @Test
    void rejectsUnknownUsersBeforeCreatingInvitations() {
        current(group, owner);
        assertEquals(NOT_FOUND, assertThrows(FamilyException.class, () -> invite.execute(actor, id, user)).reason());
        verifyNoInteractions(invitations);
    }

    @Test
    void checksOwnerBeforeLookingUpInvitee() {
        current(group, member);
        assertEquals(INSUFFICIENT_PERMISSION,
                assertThrows(FamilyException.class, () -> invite.execute(user, id, actor)).reason());
        current(group.archive(now), owner);
        assertEquals(ARCHIVED, assertThrows(FamilyException.class, () -> invite.execute(actor, id, user)).reason());
        verifyNoInteractions(users, invitations);
    }

    @Test
    void rejectsExistingMembershipAndPendingInvitation() {
        current(group, owner);
        when(users.exists(user)).thenReturn(true);
        when(members.findActive(id, user)).thenReturn(Optional.of(member));
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> invite.execute(actor, id, user)).reason());
        when(members.findActive(id, user)).thenReturn(Optional.empty());
        when(invitations.existsPending(id, user)).thenReturn(true);
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> invite.execute(actor, id, user)).reason());
        verify(invitations, never()).insert(any());
    }

    @Test
    void inboxIncludesOnlyRecipientsOwnInvitations() {
        var inbox = new ListReceivedInvitations(invitations);
        var other = FamilyInvitation.invite(UUID.randomUUID(), group, UUID.randomUUID(), actor, now);
        when(invitations.listReceived(user)).thenReturn(List.of(other, pending));
        assertEquals(List.of(pending), inbox.execute(user));
        assertTrue(inbox.execute(actor).isEmpty());
    }

    @Test
    void acceptanceCreatesNewMembershipWithoutReusingDepartedRecord() {
        var departed = member.leave(group, now.minusSeconds(1));
        received(group, pending);
        when(members.findActive(id, user)).thenReturn(Optional.empty());
        accept.execute(user, invitationId);
        var saved = ArgumentCaptor.forClass(FamilyMember.class);
        var order = inOrder(invitations, members);
        order.verify(members).findActive(id, user);
        order.verify(invitations).updatePending(pending.accept(group, now));
        order.verify(members).insert(saved.capture());
        assertNotEquals(departed.id(), saved.getValue().id());
        assertEquals(new FamilyMember(saved.getValue().id(), id, user, FamilyRole.MEMBER, now, null), saved.getValue());
        verify(members, never()).update(any());
    }

    @Test
    void declineDoesNotCreateMembership() {
        received(group, pending);
        decline.execute(user, invitationId);
        verify(invitations).updatePending(pending.decline(group, now));
        verifyNoInteractions(members);
    }

    @Test
    void rejectsForeignInvitationMissingInvitationAndMismatchedParent() {
        denied(NOT_FOUND);
        received(group, FamilyInvitation.invite(invitationId, group, UUID.randomUUID(), actor, now));
        denied(NOT_FOUND);
        received(FamilyGroup.create(UUID.randomUUID(), "Other", actor, now), pending);
        denied(NOT_FOUND);
    }

    @Test
    void rejectsClosedInvitationsAndArchivedGroups() {
        for (var closed : List.of(pending.accept(group, now), pending.decline(group, now), pending.cancel(group))) {
            received(group, closed);
            denied(CONFLICT);
        }
        received(group.archive(now), pending);
        denied(ARCHIVED);
    }

    private void denied(FamilyException.Reason reason) {
        assertEquals(reason, assertThrows(FamilyException.class, () -> accept.execute(user, invitationId)).reason());
        assertEquals(reason, assertThrows(FamilyException.class, () -> decline.execute(user, invitationId)).reason());
        verify(invitations, never()).updatePending(any());
        verifyNoInteractions(members);
    }

    @Test
    void duplicateMembershipAtAcceptanceIsAConflict() {
        received(group, pending);
        when(members.findActive(id, user)).thenReturn(Optional.of(member));
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> accept.execute(user, invitationId)).reason());
        verify(invitations, never()).updatePending(any());
        verify(members, never()).insert(any());
    }

    @Test
    void staleInvitationPreventsInsert() {
        received(group, pending);
        doThrow(new FamilyException(CONFLICT)).when(invitations).updatePending(any());
        assertEquals(CONFLICT, assertThrows(FamilyException.class, () -> accept.execute(user, invitationId)).reason());
        verify(members, never()).insert(any());
    }

    @Test
    void membershipFailureEscapesForRollbackWithoutLeakingDetails() {
        received(group, pending);
        doThrow(new RuntimeException("private")).when(members).insert(any());
        var error = assertThrows(FamilyException.class, () -> accept.execute(user, invitationId));
        assertEquals(PERSISTENCE_FAILURE, error.reason());
        assertNull(error.getCause());
        verify(invitations).updatePending(pending.accept(group, now));
    }

    @Test
    void missingInputStopsBeforeQueries() {
        assertThrows(IllegalArgumentException.class, () -> invite.execute(actor, id, null));
        assertThrows(IllegalArgumentException.class, () -> accept.execute(user, null));
        assertThrows(IllegalArgumentException.class, () -> decline.execute(null, invitationId));
        verifyNoInteractions(groups, invitations, members, users);
    }
}
