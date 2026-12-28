package com.expensetracker.family.persistence;

import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class FamilyMemberPersistenceAdapter implements FamilyMemberRepository {
    private final FamilyMemberPanacheRepository members;

    public FamilyMemberPersistenceAdapter(FamilyMemberPanacheRepository members) {
        this.members = members;
    }

    @Override
    public List<FamilyMember> listActive(UUID familyId) {
        return members.list("familyGroupId = ?1 and leftAt is null", familyId).stream()
                .map(FamilyMemberJpaEntity::toDomain).toList();
    }

    @Override
    public Optional<FamilyMember> findActive(UUID familyId, UUID userId) {
        return members.find("familyGroupId = ?1 and userId = ?2 and leftAt is null", familyId, userId)
                .singleResultOptional().map(FamilyMemberJpaEntity::toDomain);
    }

    @Override
    public void insert(FamilyMember member) {
        members.persist(new FamilyMemberJpaEntity(member));
    }

    @Override
    public void update(FamilyMember member) {
        FamilyWrites.requireOne(members.update("""
                leftAt = ?1 where id = ?2 and familyGroupId = ?3 and userId = ?4
                and role = ?5 and leftAt is null
                """, member.leftAt(), member.id(), member.familyGroupId(), member.userId(), FamilyRole.MEMBER));
    }

    @Override
    public void transferOwnership(FamilyMember formerOwner, FamilyMember newOwner) {
        if (!formerOwner.familyGroupId().equals(newOwner.familyGroupId())
                || formerOwner.userId().equals(newOwner.userId())
                || formerOwner.role() != FamilyRole.MEMBER || newOwner.role() != FamilyRole.OWNER) {
            throw new IllegalArgumentException("Invalid transfer");
        }
        // Demote first for the immediate unique index. The lower bound is deferred until commit.
        changeRole(formerOwner, FamilyRole.OWNER);
        changeRole(newOwner, FamilyRole.MEMBER);
    }

    private void changeRole(FamilyMember member, FamilyRole expected) {
        FamilyWrites.requireOne(members.update("""
                role = ?1 where id = ?2 and familyGroupId = ?3 and userId = ?4
                and role = ?5 and leftAt is null
                """, member.role(), member.id(), member.familyGroupId(), member.userId(), expected));
    }
}
