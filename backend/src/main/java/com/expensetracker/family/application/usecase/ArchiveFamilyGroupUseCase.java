package com.expensetracker.family.application.usecase;

import java.util.UUID;

public interface ArchiveFamilyGroupUseCase {
    void execute(UUID actor, UUID familyId);
}
