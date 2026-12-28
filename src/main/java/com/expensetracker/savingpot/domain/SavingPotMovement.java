package com.expensetracker.savingpot.domain;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record SavingPotMovement(UUID id, UUID savingPotId, BigDecimal previousBalance, BigDecimal newBalance,
                                String description, UUID createdBy, Instant createdAt) {
    public SavingPotMovement {
        Objects.requireNonNull(id, "Movement ID is required");
        Objects.requireNonNull(savingPotId, "Pot ID is required");
        Objects.requireNonNull(createdBy, "Actor is required");
        Objects.requireNonNull(createdAt, "Movement time is required");
        previousBalance = SavingPot.balance(previousBalance);
        newBalance = SavingPot.balance(newBalance);
        if (previousBalance.equals(newBalance)) {
            throw new IllegalArgumentException("A movement requires a balance change");
        }
        if (description != null && (description.indexOf('\0') >= 0
                || !StandardCharsets.UTF_8.newEncoder().canEncode(description))) {
            throw new IllegalArgumentException("Invalid movement description");
        }
    }

    public BigDecimal amountChanged() {
        return newBalance.subtract(previousBalance);
    }

    @Override
    public String toString() {
        return "SavingPotMovement[id=" + id + "]";
    }
}
