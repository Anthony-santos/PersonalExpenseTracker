package com.expensetracker.savingpot.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SavingPotMovementTest {
    private final UUID id = UUID.randomUUID();
    private final UUID pot = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final Instant at = Instant.parse("2026-06-20T15:00:00Z");

    @ParameterizedTest
    @CsvSource({"100,150.0,50.00", "150,120,-30.00", "0.01,0,-0.01", "0,0.01,0.01",
            "99999999999999999.99,0,-99999999999999999.99"})
    void derivesSignedDeltaFromBothBalances(String previous, String next, String expected) {
        var movement = new SavingPotMovement(id, pot, new BigDecimal(previous), new BigDecimal(next),
                "Correction", actor, at);
        assertEquals(new BigDecimal(expected), movement.amountChanged());
        assertEquals(movement.newBalance(), movement.previousBalance().add(movement.amountChanged()));
        assertEquals("Correction", movement.description());
        assertEquals("SavingPotMovement[id=" + id + "]", movement.toString());
    }

    @ParameterizedTest
    @CsvSource({"0,0.00", "1,1.0", "-1,0", "0,-1", "0.001,2", "1,2.001",
            "100000000000000000,1", "0,100000000000000000"})
    void rejectsUnchangedOrInvalidBalances(String previous, String next) {
        assertThrows(IllegalArgumentException.class, () -> new SavingPotMovement(id, pot,
                new BigDecimal(previous), new BigDecimal(next), null, actor, at));
    }

    @Test
    void requiresAuditFieldsAndBothBalances() {
        var zero = BigDecimal.ZERO;
        var one = BigDecimal.ONE;
        assertThrows(NullPointerException.class, () -> new SavingPotMovement(null, pot, zero, one, null, actor, at));
        assertThrows(NullPointerException.class, () -> new SavingPotMovement(id, null, zero, one, null, actor, at));
        assertThrows(NullPointerException.class, () -> new SavingPotMovement(id, pot, null, one, null, actor, at));
        assertThrows(NullPointerException.class, () -> new SavingPotMovement(id, pot, zero, null, null, actor, at));
        assertThrows(NullPointerException.class, () -> new SavingPotMovement(id, pot, zero, one, null, null, at));
        assertThrows(NullPointerException.class, () -> new SavingPotMovement(id, pot, zero, one, null, actor, null));
        assertThrows(IllegalArgumentException.class, () -> new SavingPotMovement(id, pot, zero, one, "a\0b", actor, at));
    }
}
