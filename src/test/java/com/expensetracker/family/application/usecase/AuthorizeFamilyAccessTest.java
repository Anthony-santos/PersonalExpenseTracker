package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.family.application.exception.FamilyException.Reason.*;
import static com.expensetracker.family.application.model.FamilyPermission.*;
import static com.expensetracker.family.domain.FamilyRole.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthorizeFamilyAccessTest {
    private final FamilyGroupRepository groups = mock(FamilyGroupRepository.class);
    private final AuthorizeFamilyAccess access = new AuthorizeFamilyAccess(groups);
    private final UUID actor = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final FamilyGroup family = FamilyGroup.create(id, "Home", actor, Instant.EPOCH);
    private final FamilyMember owner = family.initialOwner(UUID.randomUUID());
    private final FamilyMember member = new FamilyMember(owner.id(), id, actor, MEMBER, Instant.EPOCH, null);

    private void lookup(FamilyGroup group, FamilyMember membership) {
        when(groups.findForMember(actor, id)).thenReturn(Optional.of(new FamilyMembership(group, membership)));
    }

    private void denied(FamilyPermission permission, FamilyException.Reason expected) {
        var failure = assertThrows(FamilyException.class, () -> access.execute(actor, id, permission));
        assertEquals(expected, failure.reason());
    }

    @ParameterizedTest
    @EnumSource(FamilyRole.class)
    void currentRoleDeterminesAccessEvenForTheOriginalCreator(FamilyRole role) {
        lookup(family, role == OWNER ? owner : member);
        assertEquals(role, access.execute(actor, id, READ));
        assertEquals(role, access.execute(actor, id, WRITE));
        if (role == OWNER) {
            assertEquals(OWNER, access.execute(actor, id, ADMINISTER));
        } else {
            denied(ADMINISTER, INSUFFICIENT_PERMISSION);
        }
    }

    @ParameterizedTest
    @EnumSource(FamilyRole.class)
    void archivedMembershipAllowsOnlyReads(FamilyRole role) {
        lookup(family.archive(Instant.EPOCH), role == OWNER ? owner : member);
        assertEquals(role, access.execute(actor, id, READ));
        denied(WRITE, ARCHIVED);
        denied(ADMINISTER, role == OWNER ? ARCHIVED : INSUFFICIENT_PERMISSION);
    }

    @Test
    void rechecksRoleAndMembershipAfterTransferAndRemoval() {
        when(groups.findForMember(actor, id))
                .thenReturn(Optional.of(new FamilyMembership(family, owner)))
                .thenReturn(Optional.of(new FamilyMembership(family, member)))
                .thenReturn(Optional.empty());
        assertEquals(OWNER, access.execute(actor, id, ADMINISTER));
        denied(ADMINISTER, INSUFFICIENT_PERMISSION);
        denied(READ, NOT_FOUND);
        verify(groups, times(3)).findForMember(actor, id);
    }

    @ParameterizedTest
    @EnumSource(FamilyPermission.class)
    void hidesMissingFormerAndMismatchedMemberships(FamilyPermission permission) {
        denied(permission, NOT_FOUND);
        lookup(family, member.leave(family, Instant.EPOCH));
        denied(permission, NOT_FOUND);
        var other = FamilyGroup.create(UUID.randomUUID(), "Other", actor, Instant.EPOCH);
        var unrelated = other.initialOwner(UUID.randomUUID());
        lookup(other, unrelated);
        denied(permission, NOT_FOUND);
        lookup(family, unrelated);
        denied(permission, NOT_FOUND);
        lookup(family, new FamilyMember(UUID.randomUUID(), id, UUID.randomUUID(), OWNER, Instant.EPOCH, null));
        denied(permission, NOT_FOUND);
    }

    @Test
    void invalidRequestsNeverReachPersistence() {
        assertThrows(IllegalArgumentException.class, () -> access.execute(null, id, READ));
        assertThrows(IllegalArgumentException.class, () -> access.execute(actor, null, WRITE));
        assertThrows(IllegalArgumentException.class, () -> access.execute(actor, id, null));
        verifyNoInteractions(groups);
    }

    @Test
    void failedLookupNeverReusesAnEarlierGrant() {
        when(groups.findForMember(actor, id)).thenReturn(Optional.of(new FamilyMembership(family, owner)))
                .thenThrow(new IllegalStateException("private"));
        assertEquals(OWNER, access.execute(actor, id, WRITE));
        denied(WRITE, PERSISTENCE_FAILURE);
    }
}
