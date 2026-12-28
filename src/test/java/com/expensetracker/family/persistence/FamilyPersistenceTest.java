package com.expensetracker.family.persistence;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyInvitation;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FamilyPersistenceTest {
    private final FamilyGroup group = FamilyGroup.create(UUID.randomUUID(), "Home", UUID.randomUUID(), Instant.EPOCH);
    private final UUID user = UUID.randomUUID();
    private final Instant later = Instant.EPOCH.plusSeconds(1);
    private final FamilyMember member = new FamilyMember(UUID.randomUUID(), group.id(), user,
            FamilyRole.MEMBER, Instant.EPOCH, null);

    @Test
    void preservesGroupIdentityAndLifecycle() {
        var archived = group.rename("Other", later).archive(later);
        assertEquals(archived, new FamilyGroupJpaEntity(archived).toDomain());
    }

    @Test
    void preservesMembershipHistory() {
        var owner = group.initialOwner(UUID.randomUUID());
        var departed = member.leave(group, later);
        assertEquals(owner, new FamilyMemberJpaEntity(owner).toDomain());
        assertEquals(departed, new FamilyMemberJpaEntity(departed).toDomain());
    }

    @Test
    void preservesResponseTimesIncludingUnansweredInvitations() {
        var invite = FamilyInvitation.invite(UUID.randomUUID(), group, user, group.createdBy(), Instant.EPOCH);
        for (var state : java.util.List.of(invite, invite.accept(group, later), invite.decline(group, later),
                invite.cancel(group))) {
            assertEquals(state, new FamilyInvitationJpaEntity(state).toDomain());
        }
    }

    @ParameterizedTest
    @CsvSource({"23505,family_active_owner,true", "23505,family_active_member,true",
            "23505,family_pending_invitation,true", "23514,family_requires_owner,true",
            "23505,users_email_unique,false", "23514,family_active_member,false",
            "23503,family_requires_owner,false"})
    void classifiesOnlyKnownConstraintAndStatePairs(String state, String name, boolean conflict) {
        var error = new ServerErrorMessage("C" + state + "\0n" + name + "\0Mconflict\0");
        assertEquals(conflict, FamilyWrites.isConflict(new RuntimeException(new PSQLException(error))));
    }

    @Test
    void staleInvitationResponseSignalsConflict() {
        var invitations = mock(FamilyInvitationPanacheRepository.class);
        var adapter = new FamilyInvitationPersistenceAdapter(invitations, mock(FamilyGroupPanacheRepository.class));
        var invite = FamilyInvitation.invite(UUID.randomUUID(), group, user, group.createdBy(), Instant.EPOCH);
        var error = assertThrows(FamilyException.class, () -> adapter.updatePending(invite.accept(group, later)));
        assertEquals(FamilyException.Reason.CONFLICT, error.reason());
    }

    @Test
    void failedPromotionAfterDemotionSignalsConflictForRollback() {
        var members = mock(FamilyMemberPanacheRepository.class);
        var adapter = new FamilyMemberPersistenceAdapter(members);
        var former = new FamilyMember(UUID.randomUUID(), group.id(), group.createdBy(), FamilyRole.MEMBER,
                Instant.EPOCH, null);
        var successor = new FamilyMember(member.id(), group.id(), user, FamilyRole.OWNER, member.joinedAt(), null);
        when(members.update(anyString(), any(Object[].class))).thenReturn(1, 0);
        var error = assertThrows(FamilyException.class, () -> adapter.transferOwnership(former, successor));
        assertEquals(FamilyException.Reason.CONFLICT, error.reason());
        verify(members, times(2)).update(anyString(), any(Object[].class));
    }
}
