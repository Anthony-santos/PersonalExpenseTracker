package com.expensetracker.family.persistence;

import com.expensetracker.family.application.model.ReceivedInvitation;
import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.domain.FamilyInvitation;
import com.expensetracker.family.domain.InvitationStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class FamilyInvitationPersistenceAdapter implements FamilyInvitationRepository {
    private final FamilyInvitationPanacheRepository invitations;
    private final FamilyGroupPanacheRepository groups;

    public FamilyInvitationPersistenceAdapter(FamilyInvitationPanacheRepository invitations,
                                              FamilyGroupPanacheRepository groups) {
        this.invitations = invitations;
        this.groups = groups;
    }

    @Override
    public boolean existsPending(UUID familyId, UUID invitee) {
        return invitations.count("familyGroupId = ?1 and invitedUserId = ?2 and status = ?3",
                familyId, invitee, InvitationStatus.PENDING) != 0;
    }

    @Override
    public List<FamilyInvitation> listReceived(UUID recipient) {
        return invitations.list("invitedUserId = ?1", recipient).stream()
                .map(FamilyInvitationJpaEntity::toDomain).toList();
    }

    @Override
    public Optional<ReceivedInvitation> findReceived(UUID recipient, UUID invitationId) {
        // Use the same group-first lock order as archive and membership changes.
        return groups.find("""
                from FamilyGroupJpaEntity g where g.id =
                (select i.familyGroupId from FamilyInvitationJpaEntity i where i.id = ?1 and i.invitedUserId = ?2)
                """, invitationId, recipient).withLock(LockModeType.PESSIMISTIC_WRITE).singleResultOptional()
                .flatMap(group -> invitations.find("id = ?1 and invitedUserId = ?2 and familyGroupId = ?3",
                        invitationId, recipient, group.id).singleResultOptional()
                        .map(row -> new ReceivedInvitation(group.toDomain(), row.toDomain())));
    }

    @Override
    public void insert(FamilyInvitation invitation) {
        invitations.persist(new FamilyInvitationJpaEntity(invitation));
    }

    @Override
    public void updatePending(FamilyInvitation response) {
        FamilyWrites.requireOne(invitations.update("""
                status = ?1, respondedAt = ?2 where id = ?3 and familyGroupId = ?4
                and invitedUserId = ?5 and status = ?6
                """, response.status(), response.respondedAt(), response.id(), response.familyGroupId(),
                response.invitedUserId(), InvitationStatus.PENDING));
    }

    @Override
    public void cancelPending(UUID familyId) {
        invitations.update("status = ?1 where familyGroupId = ?2 and status = ?3",
                InvitationStatus.CANCELLED, familyId, InvitationStatus.PENDING);
    }
}
