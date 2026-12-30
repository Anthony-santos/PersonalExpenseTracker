package com.expensetracker.family.controller;

import jakarta.validation.constraints.NotBlank;

public record TransferOwnershipRequest(@NotBlank String userId) {}
