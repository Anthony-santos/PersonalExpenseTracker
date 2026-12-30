package com.expensetracker.savingpot.persistence;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.domain.SavingPot;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SavingPotConcurrencyTest {
    private final SavingPotPanacheRepository rows = mock(SavingPotPanacheRepository.class);
    private final SavingPotPersistenceAdapter adapter = new SavingPotPersistenceAdapter(rows);
    private final SavingPot pot = SavingPot.open(UUID.randomUUID(), UUID.randomUUID(), "Home",
            BigDecimal.ZERO, null, UUID.randomUUID(), Instant.EPOCH, null).pot();
    private final SavingPot.BalanceChange change = pot.setBalance(BigDecimal.ONE, null, UUID.randomUUID(),
            Instant.ofEpochSecond(1), UUID.randomUUID()).orElseThrow();

    @SuppressWarnings("unchecked")
    SavingPotConcurrencyTest() {
        PanacheQuery<SavingPotJpaEntity> scoped = mock(PanacheQuery.class);
        when(rows.find("familyId = ?1 and id = ?2", pot.familyGroupId(), pot.id())).thenReturn(scoped);
        when(scoped.firstResultOptional()).thenReturn(Optional.of(new SavingPotJpaEntity(pot)));
    }

    @Test
    void staleVersionPreventsFlushAndAppend() {
        assertEquals(STALE_VERSION, assertThrows(SavingPotException.class, () -> adapter.changeBalance(change, 0)).reason());
        verify(rows, never()).flush();
        verify(rows, never()).append(any());
    }

    @Test
    void optimisticFailurePreventsAppend() {
        doThrow(new OptimisticLockException()).when(rows).flush();
        assertEquals(STALE_VERSION, assertThrows(SavingPotException.class, () -> adapter.changeBalance(change, 1)).reason());
        verify(rows, never()).append(any());
    }

    @Test
    void appendFailureEscapesTheWriteBoundary() {
        doThrow(new IllegalStateException("private")).when(rows).append(any());
        assertEquals(PERSISTENCE_FAILURE, assertThrows(SavingPotException.class,
                () -> adapter.changeBalance(change, 1)).reason());
        var order = inOrder(rows);
        order.verify(rows).flush();
        order.verify(rows).append(any());
    }

    @Test
    void recognizesWrappedCommitFailure() {
        assertEquals(STALE_VERSION, SavingPotFailures.translate(
                new RuntimeException(new OptimisticLockException())).reason());
    }
}
