package com.expensetracker.family.controller;

import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;

import java.time.Instant;
import java.util.UUID;

public record MemberResponse(UUID id, UUID familyGroupId, UUID userId, FamilyRole role,
                             Instant joinedAt, Instant leftAt) {
    static MemberResponse from(FamilyMember member) {
        return new MemberResponse(member.id(), member.familyGroupId(), member.userId(), member.role(),
                member.joinedAt(), member.leftAt());
    }
}
