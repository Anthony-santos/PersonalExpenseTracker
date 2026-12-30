package com.expensetracker.family.persistence;

import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyGroupStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class FamilyGroupPersistenceAdapter implements FamilyGroupRepository {
    private final FamilyGroupPanacheRepository groups;
    private final FamilyMemberPanacheRepository members;

    public FamilyGroupPersistenceAdapter(FamilyGroupPanacheRepository groups, FamilyMemberPanacheRepository members) {
        this.groups = groups;
        this.members = members;
    }

    @Override
    public List<FamilyMembership> listForMember(UUID actor) {
        return groups.getEntityManager().createQuery("""
                select g, m from FamilyGroupJpaEntity g join FamilyMemberJpaEntity m on m.familyGroupId = g.id
                where m.userId = :actor and m.leftAt is null
                """, Object[].class).setParameter("actor", actor).getResultList().stream()
                .map(row -> new FamilyMembership(((FamilyGroupJpaEntity) row[0]).toDomain(),
                        ((FamilyMemberJpaEntity) row[1]).toDomain()))
                .toList();
    }

    @Override
    @Transactional(Transactional.TxType.MANDATORY)
    public Optional<FamilyMembership> findForMember(UUID actor, UUID familyId) {
        // Read membership again after acquiring the group lock. A waiting writer
        // may have lost its role or membership since the initial visibility check.
        return groups.find("""
                from FamilyGroupJpaEntity g where g.id = ?1 and exists
                (select 1 from FamilyMemberJpaEntity m
                 where m.familyGroupId = g.id and m.userId = ?2 and m.leftAt is null)
                """, familyId, actor).withLock(LockModeType.PESSIMISTIC_WRITE).singleResultOptional()
                .flatMap(group -> members.find("familyGroupId = ?1 and userId = ?2 and leftAt is null", familyId, actor)
                        .singleResultOptional().map(row -> new FamilyMembership(group.toDomain(), row.toDomain())));
    }

    @Override
    public void insert(FamilyGroup group) {
        groups.persist(new FamilyGroupJpaEntity(group));
    }

    @Override
    public void update(FamilyGroup group) {
        FamilyWrites.requireOne(groups.update("name = ?1, updatedAt = ?2, status = ?3 where id = ?4 and status = ?5",
                group.name(), group.updatedAt(), group.status(), group.id(), FamilyGroupStatus.ACTIVE));
    }
}
