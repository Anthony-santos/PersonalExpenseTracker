package com.expensetracker.family.application.model;

import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyMember;

import java.util.UUID;

public record FamilyMembership(FamilyGroup group, FamilyMember member) {
    public boolean isCurrentFor(UUID actor) {
        return member.isActive() && member.userId().equals(actor) && member.familyGroupId().equals(group.id());
    }
}
