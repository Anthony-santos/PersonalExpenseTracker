package com.expensetracker.savingpot.controller;

import jakarta.validation.constraints.NotNull;

public record ArchiveSavingPotRequest(@NotNull Long version) {}
