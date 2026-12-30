package com.expensetracker.savingpot.domain;

import com.expensetracker.shared.domain.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record SavingPot(UUID id, UUID familyGroupId, String name, BigDecimal currentBalance,
                        BigDecimal targetAmount, UUID createdBy, Instant createdAt, Instant updatedAt,
                        SavingPotStatus status) {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    public SavingPot {
        Objects.requireNonNull(id, "Pot ID is required");
        Objects.requireNonNull(familyGroupId, "Family ID is required");
        Objects.requireNonNull(createdBy, "Creator is required");
        Objects.requireNonNull(createdAt, "Creation time is required");
        Objects.requireNonNull(updatedAt, "Update time is required");
        Objects.requireNonNull(status, "Pot status is required");
        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("Update precedes creation");
        }
        if (name == null || name.isBlank() || name.indexOf('\0') >= 0
                || !StandardCharsets.UTF_8.newEncoder().canEncode(name)) {
            throw new IllegalArgumentException("Pot name must be valid nonblank text");
        }
        name = name.strip();
        currentBalance = balance(currentBalance);
        if (targetAmount != null) targetAmount = new Money(targetAmount).value();
    }

    static BigDecimal balance(BigDecimal amount) {
        Objects.requireNonNull(amount, "Balance is required");
        if (amount.signum() == 0 && amount.scale() <= 2) return ZERO;
        return new Money(amount).value();
    }

    public record Opening(SavingPot pot, Optional<SavingPotMovement> movement) {}

    public static Opening open(UUID id, UUID familyGroupId, String name, BigDecimal initialBalance,
                               BigDecimal targetAmount, UUID creator, Instant at, UUID movementId) {
        var pot = new SavingPot(id, familyGroupId, name, initialBalance, targetAmount,
                creator, at, at, SavingPotStatus.ACTIVE);
        if (pot.currentBalance.signum() == 0) return new Opening(pot, Optional.empty());
        var movement = new SavingPotMovement(movementId, id, ZERO, pot.currentBalance, null, creator, at);
        return new Opening(pot, Optional.of(movement));
    }

    public record BalanceChange(SavingPot pot, SavingPotMovement movement) {}

    public Optional<BalanceChange> setBalance(BigDecimal value, String description, UUID actor,
                                               Instant at, UUID movementId) {
        if (status == SavingPotStatus.ARCHIVED) throw new IllegalStateException("Pot is archived");
        if (at.isBefore(updatedAt)) throw new IllegalArgumentException("Movement precedes the last change");
        if (value == null) throw new IllegalArgumentException("Balance is required");
        var next = balance(value);
        if (currentBalance.equals(next)) return Optional.empty();
        var movement = new SavingPotMovement(movementId, id, currentBalance, next, description, actor, at);
        var updated = new SavingPot(id, familyGroupId, name, next, targetAmount, createdBy, createdAt, at, status);
        return Optional.of(new BalanceChange(updated, movement));
    }

    public BigDecimal progress() {
        return targetAmount == null ? null
                : currentBalance.movePointRight(2).divide(targetAmount, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal remainingAmount() {
        return targetAmount == null ? null : targetAmount.subtract(currentBalance).max(ZERO);
    }

    public SavingPot withTarget(BigDecimal target, Instant at) {
        requireChange(at);
        return new SavingPot(id, familyGroupId, name, currentBalance, target, createdBy, createdAt, at, status);
    }

    public SavingPot rename(String newName, Instant at) {
        return change(newName, SavingPotStatus.ACTIVE, at);
    }

    public SavingPot archive(Instant at) {
        return change(name, SavingPotStatus.ARCHIVED, at);
    }

    private SavingPot change(String newName, SavingPotStatus next, Instant at) {
        requireChange(at);
        return new SavingPot(id, familyGroupId, newName, currentBalance, targetAmount, createdBy, createdAt, at, next);
    }

    private void requireChange(Instant at) {
        if (status == SavingPotStatus.ARCHIVED) throw new IllegalStateException("Pot is archived");
        if (at.isBefore(updatedAt)) throw new IllegalArgumentException("Update precedes the last change");
    }

    @Override
    public String toString() {
        return "SavingPot[id=" + id + "]";
    }
}
