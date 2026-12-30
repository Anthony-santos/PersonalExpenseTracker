package com.expensetracker.savingpot.controller;

import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.domain.SavingPotStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SavingPotResponse(UUID id, UUID familyGroupId, String name, BigDecimal currentBalance,
        BigDecimal targetAmount, UUID createdBy, Instant createdAt, Instant updatedAt, SavingPotStatus status,
        long version, BigDecimal progress, BigDecimal remainingAmount) {
    static SavingPotResponse from(SavingPotResult result) {
        var pot = result.pot();
        return new SavingPotResponse(pot.id(), pot.familyGroupId(), pot.name(), pot.currentBalance(),
                pot.targetAmount(), pot.createdBy(), pot.createdAt(), pot.updatedAt(), pot.status(),
                result.version(), pot.progress(), pot.remainingAmount());
    }
}
