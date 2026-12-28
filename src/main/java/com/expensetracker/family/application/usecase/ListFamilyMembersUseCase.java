package com.expensetracker.family.application.usecase;

import com.expensetracker.family.domain.FamilyMember;

import java.util.List;
import java.util.UUID;

public interface ListFamilyMembersUseCase {
    List<FamilyMember> execute(UUID actor, UUID familyId);
}
