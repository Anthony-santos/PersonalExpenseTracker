package com.expensetracker.savingpot.controller;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SetBalanceRequest(@NotNull BigDecimal newBalance, @NotNull Long version, String description) {}
