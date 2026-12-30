package com.expensetracker.family.application.usecase;

import java.util.UUID;

public interface LeaveFamilyGroupUseCase {
    void execute(UUID actor, UUID familyId);
}
