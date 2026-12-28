package com.expensetracker.family.application.usecase;

import java.util.UUID;

public interface AcceptFamilyInvitationUseCase {
    void execute(UUID actor, UUID invitationId);
}
