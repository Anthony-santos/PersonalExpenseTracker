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

class SavingPotGoalTest {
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

    private final UpdateSavingPot update = new UpdateSavingPot(access, pots, clock);

    @Test
    void setsChangesAndClearsWithoutChangingTheBalanceOrHistory() {
        var current = opening.pot();
        assertNull(current.progress());
        assertNull(current.remainingAmount());
        stored(current, 1);
        when(pots.update(any(), anyLong())).thenAnswer(call -> call.<Long>getArgument(1) + 1);
        var set = update.execute(actor, family, id, 1, null, true, new BigDecimal("300"));
        assertEquals(new BigDecimal("33.33"), set.pot().progress());
        assertEquals(new BigDecimal("200.00"), set.pot().remainingAmount());
        stored(set.pot(), 2);
        var changed = update.execute(actor, family, id, 2, null, true, new BigDecimal("80"));
        assertEquals(new BigDecimal("125.00"), changed.pot().progress());
        assertEquals(new BigDecimal("0.00"), changed.pot().remainingAmount());
        stored(changed.pot(), 3);
        var cleared = update.execute(actor, family, id, 3, null, true, null);
        assertNull(cleared.pot().progress());
        assertNull(cleared.pot().remainingAmount());
        assertEquals(current.currentBalance(), cleared.pot().currentBalance());
        assertEquals(4, cleared.version());
        verify(pots, never()).changeBalance(any(), anyLong());
    }

    @Test
    void combinedPatchWritesOnceAndOmissionPreservesGoal() {
        stored(opening.pot(), 1);
        var result = update.execute(actor, family, id, 1, "Travel", true, new BigDecimal("100"));
        assertEquals(new BigDecimal("100.00"), result.pot().progress());
        assertEquals("Travel", result.pot().name());
        verify(pots).update(result.pot(), 1);
        verify(pots).existsOther(family, "travel", id);
        stored(result.pot(), 2);
        assertEquals(result.pot().targetAmount(),
                update.execute(actor, family, id, 2, "Trip", false, null).pot().targetAmount());
    }

    @Test
    void rejectsInvalidOrEmptyChanges() {
        stored(opening.pot(), 1);
        for (String invalid : List.of("0", "-1", "2.001", "1E17")) {
            assertThrows(IllegalArgumentException.class,
                    () -> update.execute(actor, family, id, 1, null, true, new BigDecimal(invalid)));
        }
        assertThrows(IllegalArgumentException.class, () -> update.execute(actor, family, id, 1, null, false, null));
        verify(pots, never()).update(any(), anyLong());
    }

    @Test
    void staleAndArchivedGoalsCannotBeChanged() {
        stored(opening.pot(), 2);
        assertEquals(STALE_VERSION, assertThrows(SavingPotException.class,
                () -> update.execute(actor, family, id, 1, null, true, BigDecimal.ONE)).reason());
        stored(opening.pot().archive(clock.instant()), 3);
        assertEquals(ARCHIVED, assertThrows(SavingPotException.class,
                () -> update.execute(actor, family, id, 3, null, true, null)).reason());
        verify(pots, never()).update(any(), anyLong());
    }
}
