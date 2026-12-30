package com.expensetracker.savingpot.application.model;

import com.expensetracker.savingpot.domain.SavingPotMovement;

public record MovementResult(SavingPotMovement movement, long version) {}
