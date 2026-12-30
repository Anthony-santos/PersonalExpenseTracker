package com.expensetracker.infrastructure.config;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.usecase.AuthorizeFamilyAccess;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.category.application.exception.CategoryException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilyCategoryAccessAdapterTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID familyId = UUID.randomUUID();
    private final FamilyGroup family = FamilyGroup.create(familyId, "Home", UUID.randomUUID(), Instant.EPOCH);
    private final FamilyGroupRepository groups = mock(FamilyGroupRepository.class);
    private final FamilyCategoryAccessAdapter access = new FamilyCategoryAccessAdapter(new AuthorizeFamilyAccess(groups));

    @ParameterizedTest
    @EnumSource(FamilyRole.class)
    void currentRoleAllowsBothOperationsUntilArchive(FamilyRole role) {
        var member = new FamilyMember(UUID.randomUUID(), familyId, actor, role, Instant.EPOCH, null);
        var active = Optional.of(new FamilyMembership(family, member));
        var archived = Optional.of(new FamilyMembership(family.archive(Instant.EPOCH), member));
        when(groups.findForMember(actor, familyId)).thenReturn(active).thenReturn(active)
                .thenReturn(archived).thenReturn(archived);
        access.requireRead(actor, familyId);
        access.requireWrite(actor, familyId);
        access.requireRead(actor, familyId);
        assertEquals(ARCHIVED, assertThrows(CategoryException.class, () -> access.requireWrite(actor, familyId)).reason());
    }

    @Test
    void removalRevokesReadsAndWrites() {
        var member = new FamilyMember(UUID.randomUUID(), familyId, actor, FamilyRole.MEMBER, Instant.EPOCH, null);
        when(groups.findForMember(actor, familyId))
                .thenReturn(Optional.of(new FamilyMembership(family, member))).thenReturn(Optional.empty());
        access.requireRead(actor, familyId);
        assertEquals(NOT_FOUND, assertThrows(CategoryException.class, () -> access.requireRead(actor, familyId)).reason());
        assertEquals(NOT_FOUND, assertThrows(CategoryException.class, () -> access.requireWrite(actor, familyId)).reason());
    }

    @Test
    void membershipInAnotherFamilyDoesNotGrantAccess() {
        var otherId = UUID.randomUUID();
        var member = new FamilyMember(UUID.randomUUID(), familyId, actor, FamilyRole.MEMBER, Instant.EPOCH, null);
        when(groups.findForMember(actor, familyId)).thenReturn(Optional.of(new FamilyMembership(family, member)));
        access.requireRead(actor, familyId);
        assertEquals(NOT_FOUND, assertThrows(CategoryException.class, () -> access.requireRead(actor, otherId)).reason());
        verify(groups).findForMember(actor, otherId);
    }

    @Test
    void lookupFailureIsSanitized() {
        when(groups.findForMember(actor, familyId)).thenThrow(new RuntimeException("private"));
        var error = assertThrows(CategoryException.class, () -> access.requireWrite(actor, familyId));
        assertEquals(PERSISTENCE_FAILURE, error.reason());
        assertNull(error.getCause());
    }
}
