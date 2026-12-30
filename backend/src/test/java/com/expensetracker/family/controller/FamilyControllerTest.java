package com.expensetracker.family.controller;

import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.application.usecase.*;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyInvitation;
import com.expensetracker.family.domain.FamilyRole;
import com.expensetracker.family.domain.InvitationStatus;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.StrictJsonReader;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilyControllerTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final FamilyGroup family = FamilyGroup.create(id, "Home", actor, Instant.EPOCH);
    private final FamilyInvitation invitation = FamilyInvitation.invite(UUID.randomUUID(), family, target, actor,
            Instant.EPOCH);
    private final AuthenticatedUser identity = mock(AuthenticatedUser.class);
    private final CreateFamilyGroupUseCase create = mock(CreateFamilyGroupUseCase.class);
    private final ListFamilyGroupsUseCase list = mock(ListFamilyGroupsUseCase.class);
    private final GetFamilyGroupUseCase get = mock(GetFamilyGroupUseCase.class);
    private final UpdateFamilyGroupUseCase update = mock(UpdateFamilyGroupUseCase.class);
    private final ArchiveFamilyGroupUseCase archive = mock(ArchiveFamilyGroupUseCase.class);
    private final InviteFamilyMemberUseCase invite = mock(InviteFamilyMemberUseCase.class);
    private final FamilyController groups = new FamilyController(identity, create, list, get, update, archive, invite);

    @Test
    void creationLocatesTheNewFamilyAndReadsReturnTheSamePublicFields() {
        when(identity.id()).thenReturn(actor);
        var uri = mock(UriInfo.class);
        when(uri.getAbsolutePathBuilder()).thenReturn(UriBuilder.fromUri("https://example.org/api/v1/families"));
        var result = FamilyGroupResult.from(family);
        when(create.execute(actor, "Home")).thenReturn(result);
        when(get.execute(actor, id)).thenReturn(result);
        when(list.execute(actor)).thenReturn(List.of(result));
        var response = groups.create(new FamilyNameRequest("Home"), uri);
        assertEquals(201, response.getStatus());
        assertEquals(URI.create("https://example.org/api/v1/families/" + id), response.getLocation());
        var expected = new FamilyResponse(id, "Home", actor, Instant.EPOCH, Instant.EPOCH, family.status());
        assertEquals(expected, response.getEntity());
        assertEquals(expected, groups.get(id.toString()));
        assertEquals(List.of(expected), groups.list());
    }

    @Test
    void renameAndArchiveUseTheAuthenticatedActor() {
        when(identity.id()).thenReturn(actor);
        when(update.execute(actor, id, "New")).thenReturn(FamilyGroupResult.from(family.rename("New", Instant.EPOCH)));
        assertEquals("New", groups.update(id.toString(), new FamilyNameRequest("New")).name());
        groups.archive(id.toString());
        verify(archive).execute(actor, id);
    }

    @Test
    void invitationUsesSeparateInviterAndRecipientIdentities() {
        when(identity.id()).thenReturn(actor);
        when(invite.execute(actor, id, target)).thenReturn(invitation);
        var created = groups.invite(id.toString(), new InviteMemberRequest(target.toString()));
        var expected = new InvitationResponse(invitation.id(), id, target, actor, InvitationStatus.PENDING,
                Instant.EPOCH, null);
        assertEquals(201, created.getStatus());
        assertEquals(expected, created.getEntity());

        var inbox = mock(ListReceivedInvitationsUseCase.class);
        var accept = mock(AcceptFamilyInvitationUseCase.class);
        var decline = mock(DeclineFamilyInvitationUseCase.class);
        var controller = new FamilyInvitationController(identity, inbox, accept, decline);
        when(identity.id()).thenReturn(target);
        when(inbox.execute(target)).thenReturn(List.of(invitation));
        assertEquals(List.of(expected), controller.inbox());
        controller.accept(invitation.id().toString());
        verify(accept).execute(target, invitation.id());
        var other = UUID.randomUUID();
        controller.decline(other.toString());
        verify(decline).execute(target, other);
    }

    @Test
    void memberOperationsKeepTargetDistinctFromActor() {
        when(identity.id()).thenReturn(actor);
        var roster = mock(ListFamilyMembersUseCase.class);
        var leave = mock(LeaveFamilyGroupUseCase.class);
        var remove = mock(RemoveFamilyMemberUseCase.class);
        var transfer = mock(TransferFamilyOwnershipUseCase.class);
        var controller = new FamilyMemberController(identity, roster, leave, remove, transfer);
        var owner = family.initialOwner(UUID.randomUUID());
        when(roster.execute(actor, id)).thenReturn(List.of(owner));
        assertEquals(List.of(new MemberResponse(owner.id(), id, actor, FamilyRole.OWNER, Instant.EPOCH, null)),
                controller.members(id.toString()));
        controller.remove(id.toString(), target.toString());
        controller.transfer(id.toString(), new TransferOwnershipRequest(target.toString()));
        controller.leave(id.toString());
        verify(remove).execute(actor, id, target);
        verify(transfer).execute(actor, id, target);
        verify(leave).execute(actor, id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "invalid", "1-2-3-4-5", "00000000-0000-0000-0000-00000000000z"})
    void rejectsInvalidIdentifiersBeforeDelegation(String invalid) {
        when(identity.id()).thenReturn(actor);
        assertThrows(IllegalArgumentException.class, () -> groups.get(invalid));
        assertThrows(IllegalArgumentException.class, () -> groups.invite(id.toString(), new InviteMemberRequest(invalid)));
        verifyNoInteractions(get, invite);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"name\":123}", "{\"name\":\"A\",\"createdBy\":\"B\"}",
            "{\"name\":\"A\",\"name\":\"B\"}", "{\"name\":\"A\"} {}"})
    void rejectsCoercionIdentityInjectionDuplicatesAndTrailingJson(String json) {
        var reader = new StrictJsonReader().apply(new ObjectMapper(), FamilyNameRequest.class);
        assertThrows(JsonProcessingException.class, () -> reader.readValue(json));
    }
}
