package com.expensetracker.infrastructure.config;

import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.usecase.AuthorizeFamilyAccess;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.application.usecase.*;
import com.expensetracker.savingpot.domain.SavingPot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilySavingPotAccessAdapterTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
    private final FamilyGroup group = FamilyGroup.create(family, "Home", UUID.randomUUID(), Instant.EPOCH);
    private final FamilyGroupRepository groups = mock(FamilyGroupRepository.class);
    private final FamilySavingPotAccessAdapter access = new FamilySavingPotAccessAdapter(new AuthorizeFamilyAccess(groups));
    private final SavingPotRepository pots = mock(SavingPotRepository.class);
    private final CreateSavingPot create = new CreateSavingPot(access, pots, clock);
    private final ListSavingPots list = new ListSavingPots(access, pots);
    private final GetSavingPot get = new GetSavingPot(access, pots);
    private final RenameSavingPot rename = new RenameSavingPot(access, pots, clock);
    private final ArchiveSavingPot archive = new ArchiveSavingPot(access, pots, clock);
    private final SavingPot pot = SavingPot.open(id, family, "Trip", BigDecimal.ZERO, null,
            group.createdBy(), Instant.EPOCH, null).pot();

    private Optional<FamilyMembership> membership(FamilyGroup current, FamilyRole role) {
        return Optional.of(new FamilyMembership(current,
                new FamilyMember(UUID.randomUUID(), family, actor, role, Instant.EPOCH, null)));
    }

    @ParameterizedTest
    @EnumSource(FamilyRole.class)
    void bothRolesCanManagePotsCreatedByOthers(FamilyRole role) {
        when(groups.findForMember(actor, family)).thenReturn(membership(group, role));
        var current = new SavingPotResult(pot, 1);
        when(pots.find(family, id)).thenReturn(Optional.of(current));
        when(pots.list(family)).thenReturn(List.of(current));
        when(pots.update(any(), eq(1L))).thenReturn(2L);
        assertEquals(actor, create.execute(actor, family, "New", BigDecimal.ZERO, null).pot().createdBy());
        assertEquals(List.of(current), list.execute(actor, family));
        assertEquals(current, get.execute(actor, family, id));
        var renamed = rename.execute(actor, family, id, 1, "Other");
        assertEquals(group.createdBy(), renamed.pot().createdBy());
        when(pots.find(family, id)).thenReturn(Optional.of(renamed));
        archive.execute(actor, family, id, 2);
        verify(pots).update(renamed.pot().archive(Instant.EPOCH), 2);
        verify(groups, times(5)).findForMember(actor, family);
    }

    @Test
    void archivedFamilyIsReadableButBlocksEveryMutation() {
        when(groups.findForMember(actor, family)).thenReturn(membership(group.archive(Instant.EPOCH), FamilyRole.OWNER));
        when(pots.find(family, id)).thenReturn(Optional.of(new SavingPotResult(pot, 1)));
        assertEquals(pot, get.execute(actor, family, id).pot());
        assertEquals(ARCHIVED, assertThrows(SavingPotException.class,
                () -> create.execute(actor, family, "New", BigDecimal.ZERO, null)).reason());
        assertEquals(ARCHIVED, assertThrows(SavingPotException.class,
                () -> rename.execute(actor, family, id, 1, "Other")).reason());
        assertEquals(ARCHIVED, assertThrows(SavingPotException.class,
                () -> archive.execute(actor, family, id, 1)).reason());
        verify(pots).find(family, id);
        verifyNoMoreInteractions(pots);
    }

    @Test
    void removalBlocksFurtherReadsAndWritesBeforePotAccess() {
        when(groups.findForMember(actor, family)).thenReturn(membership(group, FamilyRole.MEMBER))
                .thenReturn(Optional.empty());
        assertTrue(list.execute(actor, family).isEmpty());
        assertEquals(NOT_FOUND, assertThrows(SavingPotException.class, () -> list.execute(actor, family)).reason());
        assertEquals(NOT_FOUND, assertThrows(SavingPotException.class, () -> get.execute(actor, family, id)).reason());
        assertEquals(NOT_FOUND, assertThrows(SavingPotException.class,
                () -> archive.execute(actor, family, id, 1)).reason());
        verify(pots).list(family);
        verifyNoMoreInteractions(pots);
    }

    @Test
    void failedAuthorizationLookupDoesNotExposeStorageDetails() {
        when(groups.findForMember(actor, family)).thenThrow(new IllegalStateException("private"));
        var failure = assertThrows(SavingPotException.class, () -> list.execute(actor, family));
        assertEquals(PERSISTENCE_FAILURE, failure.reason());
        assertNull(failure.getCause());
        verifyNoInteractions(pots);
    }
}
