package com.expensetracker.family.application.model;

import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyGroupStatus;

import java.time.Instant;
import java.util.UUID;

public record FamilyGroupResult(UUID id, String name, UUID createdBy, Instant createdAt,
                                Instant updatedAt, FamilyGroupStatus status) {
    public static FamilyGroupResult from(FamilyGroup group) {
        return new FamilyGroupResult(group.id(), group.name(), group.createdBy(),
                group.createdAt(), group.updatedAt(), group.status());
    }

    @Override
    public String toString() {
        return "FamilyGroupResult[id=" + id + "]";
    }
}
