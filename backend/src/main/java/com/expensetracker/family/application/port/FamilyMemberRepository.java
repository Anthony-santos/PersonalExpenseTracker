package com.expensetracker.family.application.port;

import com.expensetracker.family.domain.FamilyMember;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FamilyMemberRepository {
    List<FamilyMember> listActive(UUID familyId);

    Optional<FamilyMember> findActive(UUID familyId, UUID userId);

    // Must commit with family creation or invitation acceptance. Never overwrite prior memberships.
    void insert(FamilyMember member);

    void update(FamilyMember member);

    // Recheck both active roles and persist both changes in one transaction.
    void transferOwnership(FamilyMember formerOwner, FamilyMember newOwner);
}
