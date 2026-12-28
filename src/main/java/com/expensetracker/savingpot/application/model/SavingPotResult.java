package com.expensetracker.savingpot.application.model;

import com.expensetracker.savingpot.domain.SavingPot;

import java.util.Objects;

public record SavingPotResult(SavingPot pot, long version) {
    public SavingPotResult {
        Objects.requireNonNull(pot, "Pot is required");
        if (version < 0) throw new IllegalArgumentException("Invalid version");
    }
}
