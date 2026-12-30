package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.domain.SavingPot;
import org.junit.jupiter.api.Test;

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

class SavingPotBalanceTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Clock clock = Clock.fixed(Instant.ofEpochSecond(10), ZoneOffset.UTC);
    private final FamilySavingPotAccess access = mock(FamilySavingPotAccess.class);
    private final SavingPotRepository pots = mock(SavingPotRepository.class);
    private final SavingPot.Opening opening = SavingPot.open(id, family, "Trip", new BigDecimal("100"),
            null, UUID.randomUUID(), Instant.EPOCH, UUID.randomUUID());

    private void stored(SavingPot pot, long version) {
        when(pots.find(family, id)).thenReturn(Optional.of(new SavingPotResult(pot, version)));
    }

    private final SetSavingPotBalance set = new SetSavingPotBalance(access, pots, clock);
    private final ListSavingPotMovements history = new ListSavingPotMovements(access, pots);

    @Test
    void traceOpeningDepositWithdrawalAndCorrection() {
        stored(opening.pot(), 1);
        when(pots.changeBalance(any(), anyLong())).thenAnswer(call -> {
            SavingPot.BalanceChange change = call.getArgument(0);
            long version = call.<Long>getArgument(1) + 1;
            stored(change.pot(), version);
            return version;
        });
        var deposit = set.execute(actor, family, id, 1, new BigDecimal("150"), "Deposit").orElseThrow();
        var withdrawal = set.execute(actor, family, id, 2, new BigDecimal("120"), null).orElseThrow();
        var correction = set.execute(actor, family, id, 3, new BigDecimal("125"), "Correction").orElseThrow();
        var movements = List.of(opening.movement().orElseThrow(), deposit.movement(), withdrawal.movement(), correction.movement());
        when(pots.history(family, id)).thenReturn(movements);
        var entries = history.execute(actor, family, id);
        assertEquals(List.of("100.00", "50.00", "-30.00", "5.00"),
                entries.stream().map(m -> m.amountChanged().toPlainString()).toList());
        assertEquals(4, correction.version());
        assertEquals(actor, withdrawal.movement().createdBy());
        assertEquals(clock.instant(), deposit.movement().createdAt());
        assertEquals("Correction", correction.movement().description());
        assertNotEquals(correction.movement().id(), withdrawal.movement().id());
        assertThrows(UnsupportedOperationException.class, entries::clear);
        verify(access, times(3)).requireWrite(actor, family);
    }

    @Test
    void checksVersionEvenOnNoOp() {
        stored(opening.pot(), 1);
        assertTrue(set.execute(actor, family, id, 1, new BigDecimal("100.0"), null).isEmpty());
        assertEquals(STALE_VERSION, assertThrows(SavingPotException.class,
                () -> set.execute(actor, family, id, 0, new BigDecimal("100"), null)).reason());
        verify(pots, never()).changeBalance(any(), anyLong());
    }

    @Test
    void invalidAmountsAndArchivedPotsDoNotWrite() {
        stored(opening.pot(), 1);
        for (String invalid : List.of("-1", "0.001", "1E+17")) {
            assertThrows(IllegalArgumentException.class,
                    () -> set.execute(actor, family, id, 1, new BigDecimal(invalid), null));
        }
        stored(opening.pot().archive(clock.instant()), 2);
        assertEquals(ARCHIVED, assertThrows(SavingPotException.class,
                () -> set.execute(actor, family, id, 2, BigDecimal.ZERO, null)).reason());
        verify(pots, never()).changeBalance(any(), anyLong());
    }

    @Test
    void archivedHistoryRemainsReadableAndExcludesOtherPots() {
        stored(opening.pot().archive(clock.instant()), 2);
        var other = SavingPot.open(UUID.randomUUID(), family, "Other", BigDecimal.ONE, null,
                actor, Instant.EPOCH, UUID.randomUUID());
        when(pots.history(family, id)).thenReturn(List.of(opening.movement().get(), other.movement().get()));
        assertEquals(List.of(opening.movement().get()), history.execute(actor, family, id));
        verify(access).requireRead(actor, family);
    }

    @Test
    void foreignParentAndRemovedMemberCannotAccessHistory() {
        assertEquals(NOT_FOUND, assertThrows(SavingPotException.class,
                () -> history.execute(actor, UUID.randomUUID(), id)).reason());
        doThrow(new SavingPotException(NOT_FOUND)).when(access).requireRead(actor, family);
        assertThrows(SavingPotException.class, () -> history.execute(actor, family, id));
        verify(pots, never()).history(any(), any());
    }

    @Test
    void neverBackdatesAMovement() {
        var recent = opening.pot().rename("New", clock.instant().plusSeconds(1));
        stored(recent, 2);
        assertThrows(IllegalArgumentException.class, () -> set.execute(actor, family, id, 2, BigDecimal.ZERO, null));
        verify(pots, never()).changeBalance(any(), anyLong());
    }
}
