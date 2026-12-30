package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.domain.FamilyMember;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ListFamilyMembers implements ListFamilyMembersUseCase {
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;

    public ListFamilyMembers(FamilyGroupRepository groups,
                             FamilyMemberRepository members) {
        this.groups = Objects.requireNonNull(groups);
        this.members = Objects.requireNonNull(members);
    }

    @Override
    public List<FamilyMember> execute(UUID actor, UUID familyId) {
        FamilyAccess.current(groups, actor, familyId);
        return FamilyAccess.query(() -> members.listActive(familyId)).stream()
                .filter(member -> member.familyGroupId().equals(familyId) && member.isActive())
                .toList();
    }
}
