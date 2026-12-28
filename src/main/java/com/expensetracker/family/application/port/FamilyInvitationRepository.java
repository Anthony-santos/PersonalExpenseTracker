package com.expensetracker.family.application.port;

import com.expensetracker.family.application.model.ReceivedInvitation;
import com.expensetracker.family.domain.FamilyInvitation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FamilyInvitationRepository {
    boolean existsPending(UUID familyId, UUID invitee);

    List<FamilyInvitation> listReceived(UUID recipient);

    Optional<ReceivedInvitation> findReceived(UUID recipient, UUID invitationId);

    void insert(FamilyInvitation invitation);

    // Require a still-pending invitation. Acceptance must commit with the new membership.
    void updatePending(FamilyInvitation response);

    // Cancel only pending invitations in this family within the archive transaction.
    void cancelPending(UUID familyId);
}
