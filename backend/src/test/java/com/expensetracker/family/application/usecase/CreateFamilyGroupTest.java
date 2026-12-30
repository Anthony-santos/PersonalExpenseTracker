package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyGroupStatus;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CreateFamilyGroupTest {
    private final FamilyGroupRepository groups = mock(FamilyGroupRepository.class);
    private final FamilyMemberRepository members = mock(FamilyMemberRepository.class);
    private final UUID actor = UUID.randomUUID();
    private final Instant now = Instant.parse("2026-12-27T12:00:00Z");
    private final CreateFamilyGroup create = new CreateFamilyGroup(groups, members, Clock.fixed(now, ZoneOffset.UTC));

    @Test
    void createsGroupThenInitialOwnerWithoutPriorMembership() {
        var result = create.execute(actor, "Home");
        var family = ArgumentCaptor.forClass(FamilyGroup.class);
        var owner = ArgumentCaptor.forClass(FamilyMember.class);
        var order = inOrder(groups, members);
        order.verify(groups).insert(family.capture());
        order.verify(members).insert(owner.capture());
        verifyNoMoreInteractions(groups, members);
        assertEquals(new FamilyGroupResult(result.id(), "Home", actor, now, now, FamilyGroupStatus.ACTIVE), result);
        assertEquals(FamilyGroupResult.from(family.getValue()), result);
        assertNotEquals(result.id(), owner.getValue().id());
        assertEquals(new FamilyMember(owner.getValue().id(), result.id(), actor, FamilyRole.OWNER, now, null),
                owner.getValue());
        assertNotEquals(result.id(), create.execute(actor, "Second").id());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "A\0B"})
    void invalidNamePreventsBothWrites(String name) {
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, name));
        verifyNoInteractions(groups, members);
    }

    @Test
    void missingActorPreventsCreation() {
        assertThrows(IllegalArgumentException.class, () -> create.execute(null, "Home"));
        verifyNoInteractions(groups, members);
    }

    @Test
    void failedInsertStopsBeforeMembershipAndHidesDiagnostics() {
        doThrow(new IllegalArgumentException("private row")).when(groups).insert(any());
        var failure = assertThrows(FamilyException.class, () -> create.execute(actor, "Home"));
        assertEquals(FamilyException.Reason.PERSISTENCE_FAILURE, failure.reason());
        assertNull(failure.getCause());
        assertFalse(failure.getMessage().contains("private"));
        verifyNoInteractions(members);
    }

    @Test
    void ownerInsertFailureEscapesForOuterRollback() {
        doThrow(new IllegalStateException()).when(members).insert(any());
        var failure = assertThrows(FamilyException.class, () -> create.execute(actor, "Home"));
        assertEquals(FamilyException.Reason.PERSISTENCE_FAILURE, failure.reason());
        verify(groups).insert(any());
    }
}
