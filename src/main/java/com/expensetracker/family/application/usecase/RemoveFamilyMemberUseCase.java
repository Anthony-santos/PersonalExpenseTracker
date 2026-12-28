package com.expensetracker.family.application.usecase;

import java.util.UUID;

public interface RemoveFamilyMemberUseCase {
    void execute(UUID actor, UUID familyId, UUID target);
}
