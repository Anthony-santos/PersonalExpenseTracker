package com.expensetracker.family.controller;

import jakarta.validation.constraints.NotBlank;

public record FamilyNameRequest(@NotBlank String name) {}
