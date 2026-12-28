package com.expensetracker.savingpot.controller;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class UpdateSavingPotRequest {
    @NotNull
    public Long version;
    @JsonSetter(nulls = Nulls.FAIL)
    public String name;
    private boolean targetSpecified;
    private BigDecimal targetAmount;

    @JsonSetter("targetAmount")
    public void setTargetAmount(BigDecimal value) {
        targetSpecified = true;
        targetAmount = value;
    }

    boolean targetSpecified() {
        return targetSpecified;
    }

    BigDecimal targetAmount() {
        return targetAmount;
    }
}
