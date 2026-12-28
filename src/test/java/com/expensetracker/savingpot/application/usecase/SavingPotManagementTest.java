package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.domain.SavingPot;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;
import static com.expensetracker.savingpot.domain.SavingPotStatus.ACTIVE;
import static com.expensetracker.savingpot.domain.SavingPotStatus.ARCHIVED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SavingPotManagementTest {
    private final FamilySavingPotAccess access = mock(FamilySavingPotAccess.class);
    private final SavingPotRepository pots = mock(SavingPotRepository.class);
    private final Instant now = Instant.parse("2026-12-28T12:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final SavingPot pot = new SavingPot(id, family, "Trip", BigDecimal.TEN, BigDecimal.ONE,
            UUID.randomUUID(), Instant.EPOCH, Instant.EPOCH, ACTIVE);
    private final CreateSavingPot create = new CreateSavingPot(access, pots, clock);
    private final ListSavingPots list = new ListSavingPots(access, pots);
    private final GetSavingPot get = new GetSavingPot(access, pots);
    private final RenameSavingPot rename = new RenameSavingPot(access, pots, clock);
    private final ArchiveSavingPot archive = new ArchiveSavingPot(access, pots, clock);

    @Test
    void createsOpeningAsOneWriteWithTrustedCreatorAndTime() {
        when(pots.insert(any())).thenReturn(1L);
        var result = create.execute(actor, family, "  TRIP ", BigDecimal.TEN, BigDecimal.ONE);
        var opening = ArgumentCaptor.forClass(SavingPot.Opening.class);
        var order = inOrder(access, pots);
        order.verify(access).requireWrite(actor, family);
        order.verify(pots).existsOther(family, "trip", result.pot().id());
        order.verify(pots).insert(opening.capture());
        assertEquals(result.pot(), opening.getValue().pot());
        assertEquals(1, result.version());
        assertEquals("TRIP", result.pot().name());
        assertEquals(family, result.pot().familyGroupId());
        assertEquals(actor, result.pot().createdBy());
        assertEquals(now, result.pot().createdAt());
        var movement = opening.getValue().movement().orElseThrow();
        assertEquals(result.pot().id(), movement.savingPotId());
        assertEquals(actor, movement.createdBy());
        assertEquals(result.pot().currentBalance(), movement.amountChanged());
    }

    @Test
    void zeroOpeningHasNoMovementOrTarget() {
        var result = create.execute(actor, family, "Trip", BigDecimal.ZERO, null);
        assertNull(result.pot().targetAmount());
        verify(pots).insert(argThat(opening -> opening.movement().isEmpty()));
    }

    @Test
    void archivedNamesRemainReservedForCreateAndRename() {
        when(pots.existsOther(eq(family), eq("reserve"), any())).thenReturn(true);
        when(pots.find(family, id)).thenReturn(Optional.of(new SavingPotResult(pot, 3)));
        assertEquals(DUPLICATE_NAME, assertThrows(SavingPotException.class,
                () -> create.execute(actor, family, " Reserve ", BigDecimal.ZERO, null)).reason());
        assertEquals(DUPLICATE_NAME, assertThrows(SavingPotException.class,
                () -> rename.execute(actor, family, id, 3, "RESERVE")).reason());
        verify(pots, never()).insert(any());
        verify(pots, never()).update(any(), anyLong());
    }

    @Test
    void caseOnlyRenameExcludesSelfAndPreservesFinancialAndAuditData() {
        when(pots.find(family, id)).thenReturn(Optional.of(new SavingPotResult(pot, 3)));
        var expected = new SavingPot(id, family, "TRIP", pot.currentBalance(), pot.targetAmount(),
                pot.createdBy(), pot.createdAt(), now, ACTIVE);
        when(pots.update(expected, 3)).thenReturn(4L);
        assertEquals(new SavingPotResult(expected, 4), rename.execute(actor, family, id, 3, " TRIP "));
        verify(pots).existsOther(family, "trip", id);
        verify(pots).update(expected, 3);
        assertEquals("Trip", pot.name());
    }

    @Test
    void archivePreservesHistoryAndPreventsFurtherChanges() {
        var archived = new SavingPot(id, family, pot.name(), pot.currentBalance(), pot.targetAmount(),
                pot.createdBy(), pot.createdAt(), now, ARCHIVED);
        when(pots.find(family, id)).thenReturn(Optional.of(new SavingPotResult(pot, 3)))
                .thenReturn(Optional.of(new SavingPotResult(archived, 4)));
        archive.execute(actor, family, id, 3);
        verify(pots).update(archived, 3);
        assertEquals(archived, get.execute(actor, family, id).pot());
        assertEquals(SavingPotException.Reason.ARCHIVED, assertThrows(SavingPotException.class,
                () -> rename.execute(actor, family, id, 4, "Other")).reason());
        assertEquals(SavingPotException.Reason.ARCHIVED, assertThrows(SavingPotException.class,
                () -> archive.execute(actor, family, id, 4)).reason());
        verify(pots, times(1)).update(any(), anyLong());
        assertThrows(IllegalStateException.class, () -> archived.rename("Other", now));
        assertThrows(IllegalStateException.class, () -> archived.archive(now));
    }

    @Test
    void listIncludesArchivedPotsButExcludesOtherFamilies() {
        var current = new SavingPotResult(pot, 3);
        var archived = new SavingPotResult(SavingPot.open(UUID.randomUUID(), family, "Old",
                BigDecimal.ZERO, null, actor, now, null).pot().archive(now), 2);
        var foreign = new SavingPotResult(SavingPot.open(id, UUID.randomUUID(), "Trip",
                BigDecimal.ZERO, null, actor, now, null).pot(), 1);
        when(pots.list(family)).thenReturn(List.of(current, foreign, archived));
        var result = list.execute(actor, family);
        assertEquals(List.of(current, archived), result);
        assertThrows(UnsupportedOperationException.class, result::clear);
        verify(access).requireRead(actor, family);
    }

    @Test
    void wrongParentWrongIdAndMissingRowsAreHidden() {
        var foreign = SavingPot.open(id, UUID.randomUUID(), "Trip", BigDecimal.ZERO, null, actor, now, null);
        var wrong = SavingPot.open(UUID.randomUUID(), family, "Trip", BigDecimal.ZERO, null, actor, now, null);
        for (var row : List.of(Optional.<SavingPotResult>empty(), Optional.of(new SavingPotResult(foreign.pot(), 1)),
                Optional.of(new SavingPotResult(wrong.pot(), 1)))) {
            when(pots.find(family, id)).thenReturn(row);
            assertEquals(NOT_FOUND, assertThrows(SavingPotException.class, () -> get.execute(actor, family, id)).reason());
            assertEquals(NOT_FOUND, assertThrows(SavingPotException.class,
                    () -> rename.execute(actor, family, id, 1, "Other")).reason());
            assertEquals(NOT_FOUND, assertThrows(SavingPotException.class,
                    () -> archive.execute(actor, family, id, 1)).reason());
        }
        verify(pots, never()).update(any(), anyLong());
    }

    @Test
    void staleVersionFailsBeforeNameCheckOrMutation() {
        when(pots.find(family, id)).thenReturn(Optional.of(new SavingPotResult(pot, 2)));
        assertEquals(STALE_VERSION, assertThrows(SavingPotException.class,
                () -> rename.execute(actor, family, id, 1, "New")).reason());
        assertEquals(STALE_VERSION, assertThrows(SavingPotException.class,
                () -> archive.execute(actor, family, id, 1)).reason());
        verify(pots, never()).existsOther(any(), any(), any());
        verify(pots, never()).update(any(), anyLong());
    }

    @Test
    void preservesLateConflictAndSanitizesUnexpectedStorageFailure() {
        when(pots.find(family, id)).thenReturn(Optional.of(new SavingPotResult(pot, 2)));
        when(pots.update(any(), eq(2L))).thenThrow(new SavingPotException(STALE_VERSION));
        assertEquals(STALE_VERSION, assertThrows(SavingPotException.class,
                () -> archive.execute(actor, family, id, 2)).reason());
        when(pots.insert(any())).thenThrow(new IllegalArgumentException("storage details"));
        var error = assertThrows(SavingPotException.class,
                () -> create.execute(actor, family, "Trip", BigDecimal.ZERO, null));
        assertEquals(PERSISTENCE_FAILURE, error.reason());
        assertNull(error.getCause());
    }

    @Test
    void invalidInputsDoNotReachStorage() {
        assertThrows(IllegalArgumentException.class, () -> list.execute(null, family));
        assertThrows(IllegalArgumentException.class, () -> get.execute(actor, null, id));
        assertThrows(IllegalArgumentException.class, () -> get.execute(actor, family, null));
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, family, "Trip", null, null));
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, family, " ", BigDecimal.ZERO, null));
        assertThrows(IllegalArgumentException.class, () -> archive.execute(actor, family, id, -1));
        verifyNoInteractions(pots);
    }
}
