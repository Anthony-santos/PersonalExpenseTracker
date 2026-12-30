package com.expensetracker.family.application.usecase;

import java.util.UUID;

public interface TransferFamilyOwnershipUseCase {
    void execute(UUID actor, UUID familyId, UUID target);
}
