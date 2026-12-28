package com.expensetracker.savingpot.controller;

import com.expensetracker.savingpot.domain.SavingPotMovement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovementResponse(UUID id, UUID savingPotId, BigDecimal previousBalance, BigDecimal newBalance,
                               BigDecimal amountChanged, String description, UUID createdBy, Instant createdAt) {
    static MovementResponse from(SavingPotMovement m) {
        return new MovementResponse(m.id(), m.savingPotId(), m.previousBalance(), m.newBalance(),
                m.amountChanged(), m.description(), m.createdBy(), m.createdAt());
    }
}
