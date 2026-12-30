package com.expensetracker.family.application.port;

import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.domain.FamilyGroup;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Scope both queries to the actor's current memberships, including archived families.
 * Writes require serialization with membership and archive changes in the outer transaction.
 */
public interface FamilyGroupRepository {
    List<FamilyMembership> listForMember(UUID actor);

    Optional<FamilyMembership> findForMember(UUID actor, UUID familyId);

    void insert(FamilyGroup group);

    void update(FamilyGroup group);
}
