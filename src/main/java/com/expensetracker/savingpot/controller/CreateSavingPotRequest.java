package com.expensetracker.savingpot.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateSavingPotRequest(@NotBlank String name, @NotNull BigDecimal initialBalance,
                                     BigDecimal targetAmount) {}
