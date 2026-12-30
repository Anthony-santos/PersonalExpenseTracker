package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.domain.FamilyRole;

import java.util.Objects;
import java.util.UUID;

public final class AuthorizeFamilyAccess implements AuthorizeFamilyAccessUseCase {
    private final FamilyGroupRepository groups;

    public AuthorizeFamilyAccess(FamilyGroupRepository groups) {
        this.groups = Objects.requireNonNull(groups);
    }

    @Override
    public FamilyRole execute(UUID actor, UUID familyId, FamilyPermission permission) {
        return FamilyAccess.authorize(groups, actor, familyId, permission).member().role();
    }
}
