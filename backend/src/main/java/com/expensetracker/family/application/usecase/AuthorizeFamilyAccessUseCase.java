package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.domain.FamilyRole;

import java.util.UUID;

/**
 * Call inside the protected operation's transaction. The returned role is valid
 * only for that operation. Child ownership and authorship require separate checks.
 */
public interface AuthorizeFamilyAccessUseCase {
    FamilyRole execute(UUID actor, UUID familyId, FamilyPermission permission);
}
