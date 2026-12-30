package com.expensetracker.savingpot.persistence;

import com.expensetracker.savingpot.domain.SavingPot;
import com.expensetracker.savingpot.application.exception.SavingPotException;
import jakarta.persistence.OptimisticLockException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SavingPotPersistenceTest {
    private final SavingPot.Opening opening = SavingPot.open(UUID.randomUUID(), UUID.randomUUID(), "Home",
            BigDecimal.TEN, BigDecimal.ONE, UUID.randomUUID(), Instant.EPOCH, UUID.randomUUID());
    private final SavingPotPanacheRepository rows = mock(SavingPotPanacheRepository.class);
    private final SavingPotPersistenceAdapter adapter = new SavingPotPersistenceAdapter(rows);

    @Test
    void mapsVersionedPotAndSignedWithdrawal() {
        var pot = opening.pot();
        assertEquals(pot, new SavingPotJpaEntity(pot).toDomain());
        var withdrawal = pot.setBalance(BigDecimal.ZERO, "Correction", UUID.randomUUID(),
                Instant.ofEpochSecond(1), UUID.randomUUID()).orElseThrow();
        var row = new SavingPotMovementJpaEntity(withdrawal.movement(), 2);
        assertEquals(2, row.potVersion);
        assertEquals(new BigDecimal("-10.00"), row.delta);
        assertEquals(withdrawal.movement(), row.toDomain());
        row.delta = BigDecimal.TEN;
        assertThrows(IllegalStateException.class, row::toDomain);
    }

    @Test
    void openingIsFlushedBeforeMovement() {
        long version = adapter.insert(opening);
        var order = inOrder(rows);
        order.verify(rows).persistAndFlush(any(SavingPotJpaEntity.class));
        order.verify(rows).append(argThat(m -> m.potVersion == version && m.potId.equals(opening.pot().id())));
    }

    @Test
    void uniquenessIncludesArchivedRows() {
        var pot = opening.pot();
        adapter.existsOther(pot.familyGroupId(), "home", pot.id());
        verify(rows).count("familyId = ?1 and lower(trim(name)) = ?2 and id <> ?3", pot.familyGroupId(), "home", pot.id());
    }

    @Test
    void classifiesOnlyNamedUniqueViolationAndOptimisticFailures() {
        var violation = mock(ConstraintViolationException.class);
        when(violation.getSQLState()).thenReturn("23505");
        when(violation.getConstraintName()).thenReturn("saving_pots_family_name_uq", "saving_pots_pkey");
        assertEquals(DUPLICATE_NAME, SavingPotFailures.translate(new RuntimeException(violation)).reason());
        assertEquals(PERSISTENCE_FAILURE, SavingPotFailures.translate(violation).reason());
        assertEquals(STALE_VERSION, SavingPotFailures.translate(new OptimisticLockException()).reason());
    }

    @Test
    void appendFailurePropagatesSanitizedError() {
        doThrow(new IllegalStateException("internal")).when(rows).append(any());
        var error = assertThrows(SavingPotException.class, () -> adapter.insert(opening));
        assertEquals(PERSISTENCE_FAILURE, error.reason());
        assertNull(error.getCause());
    }
}
