package com.expensetracker.family.application.usecase;

import com.expensetracker.family.domain.FamilyInvitation;

import java.util.List;
import java.util.UUID;

public interface ListReceivedInvitationsUseCase {
    List<FamilyInvitation> execute(UUID actor);
}
