package com.expensetracker.family.application.usecase;

import com.expensetracker.family.domain.FamilyInvitation;

import java.util.UUID;

public interface InviteFamilyMemberUseCase {
    FamilyInvitation execute(UUID actor, UUID familyId, UUID invitee);
}
