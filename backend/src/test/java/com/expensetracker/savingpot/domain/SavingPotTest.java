package com.expensetracker.savingpot.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static com.expensetracker.savingpot.domain.SavingPotStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class SavingPotTest {
    private final UUID id = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final UUID movementId = UUID.randomUUID();
    private final Instant at = Instant.parse("2026-05-20T12:00:00Z");

    private SavingPot.Opening open(String name, BigDecimal balance, BigDecimal target) {
        return SavingPot.open(id, family, name, balance, target, actor, at, movementId);
    }

    @Test
    void positiveOpeningPairsPotAndMovementWithSameCreatorAndTimestamp() {
        var opening = open("  Rainy  day  ", new BigDecimal("100"), new BigDecimal("250.5"));
        var pot = opening.pot();
        assertEquals(id, pot.id());
        assertEquals(family, pot.familyGroupId());
        assertEquals(actor, pot.createdBy());
        assertEquals(at, pot.createdAt());
        assertEquals(at, pot.updatedAt());
        assertEquals(ACTIVE, pot.status());
        assertEquals("Rainy  day", pot.name());
        assertEquals(new BigDecimal("100.00"), pot.currentBalance());
        assertEquals(new BigDecimal("250.50"), pot.targetAmount());
        var movement = opening.movement().orElseThrow();
        assertEquals(movementId, movement.id());
        assertEquals(id, movement.savingPotId());
        assertEquals(actor, movement.createdBy());
        assertEquals(at, movement.createdAt());
        assertEquals(new BigDecimal("0.00"), movement.previousBalance());
        assertEquals(pot.currentBalance(), movement.newBalance());
        assertEquals(pot.currentBalance(), movement.amountChanged());
        assertNull(movement.description());
        assertEquals("SavingPot[id=" + id + "]", pot.toString());
    }

    @Test
    void zeroOpeningNeedsNeitherGoalNorMovement() {
        var opening = SavingPot.open(id, family, "Home", BigDecimal.ZERO, null, actor, at, null);
        assertEquals(new BigDecimal("0.00"), opening.pot().currentBalance());
        assertNull(opening.pot().targetAmount());
        assertTrue(opening.movement().isEmpty());
    }

    @Test
    void maximumBalanceCanExceedGoalWithoutRounding() {
        var max = new BigDecimal("99999999999999999.99");
        var opening = open("Trip", max, new BigDecimal("0.01"));
        assertEquals(max, opening.pot().currentBalance());
        assertEquals(max, opening.movement().orElseThrow().amountChanged());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u2003", "a\0b", "\uD800"})
    void rejectsMissingBlankAndInvalidNames(String name) {
        assertThrows(IllegalArgumentException.class, () -> open(name, BigDecimal.ZERO, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "0.000", "1.001", "1.000", "100000000000000000", "1E+2147483647"})
    void rejectsInvalidBalanceAndTarget(String value) {
        var amount = new BigDecimal(value);
        assertThrows(IllegalArgumentException.class, () -> open("Trip", amount, null));
        assertThrows(IllegalArgumentException.class, () -> open("Trip", BigDecimal.ZERO, amount));
    }

    @Test
    void zeroIsNotAValidGoal() {
        assertThrows(IllegalArgumentException.class, () -> open("Trip", BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    void requiresIdentityFamilyCreatorBalanceAndTime() {
        assertThrows(NullPointerException.class, () -> open("Trip", null, null));
        assertThrows(NullPointerException.class, () -> SavingPot.open(null, family, "Trip", BigDecimal.ZERO, null, actor, at, null));
        assertThrows(NullPointerException.class, () -> SavingPot.open(id, null, "Trip", BigDecimal.ZERO, null, actor, at, null));
        assertThrows(NullPointerException.class, () -> SavingPot.open(id, family, "Trip", BigDecimal.ZERO, null, null, at, null));
        assertThrows(NullPointerException.class, () -> SavingPot.open(id, family, "Trip", BigDecimal.ZERO, null, actor, null, null));
        assertThrows(NullPointerException.class, () -> SavingPot.open(id, family, "Trip", BigDecimal.ONE, null, actor, at, null));
    }

    @Test
    void restoresArchivedStateWithoutCreatingAnOpening() {
        var archived = new SavingPot(id, family, "Trip", BigDecimal.TEN, null, actor, at, at.plusSeconds(1), ARCHIVED);
        assertEquals(ARCHIVED, archived.status());
        assertEquals(new BigDecimal("10.00"), archived.currentBalance());
        assertThrows(IllegalArgumentException.class, () ->
                new SavingPot(id, family, "Trip", BigDecimal.TEN, null, actor, at, at.minusSeconds(1), ACTIVE));
        assertThrows(NullPointerException.class, () ->
                new SavingPot(id, family, "Trip", BigDecimal.TEN, null, actor, at, at, null));
    }
}
