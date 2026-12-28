package com.expensetracker.family.application.usecase;

import java.util.UUID;

public interface DeclineFamilyInvitationUseCase {
    void execute(UUID actor, UUID invitationId);
}
