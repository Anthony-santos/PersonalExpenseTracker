package com.expensetracker.family.controller;

import com.expensetracker.family.application.model.FamilyGroupResult;
import com.expensetracker.family.domain.FamilyGroupStatus;

import java.time.Instant;
import java.util.UUID;

public record FamilyResponse(UUID id, String name, UUID createdBy, Instant createdAt,
                             Instant updatedAt, FamilyGroupStatus status) {
    static FamilyResponse from(FamilyGroupResult result) {
        return new FamilyResponse(result.id(), result.name(), result.createdBy(), result.createdAt(),
                result.updatedAt(), result.status());
    }
}
