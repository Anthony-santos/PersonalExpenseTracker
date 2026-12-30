package com.expensetracker.savingpot.controller;

import com.expensetracker.savingpot.application.model.MovementResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovementReceipt(UUID movementId, BigDecimal amountChanged, BigDecimal currentBalance,
                              String description, UUID createdBy, Instant createdAt, long version) {
    static MovementReceipt from(MovementResult result) {
        var m = result.movement();
        return new MovementReceipt(m.id(), m.amountChanged(), m.newBalance(), m.description(),
                m.createdBy(), m.createdAt(), result.version());
    }
}
