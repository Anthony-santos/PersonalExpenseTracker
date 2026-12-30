package com.expensetracker.savingpot.persistence;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.domain.SavingPot;
import com.expensetracker.savingpot.domain.SavingPotMovement;
import com.expensetracker.savingpot.domain.SavingPotStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;

@ApplicationScoped
@Transactional(Transactional.TxType.MANDATORY)
public class SavingPotPersistenceAdapter implements SavingPotRepository {
    private final SavingPotPanacheRepository rows;

    public SavingPotPersistenceAdapter(SavingPotPanacheRepository rows) {
        this.rows = rows;
    }

    private Optional<SavingPotJpaEntity> scoped(UUID familyId, UUID id) {
        return rows.find("familyId = ?1 and id = ?2", familyId, id).firstResultOptional();
    }

    private static SavingPotResult result(SavingPotJpaEntity row) {
        return new SavingPotResult(row.toDomain(), row.version);
    }

    @Override
    public Optional<SavingPotResult> find(UUID familyId, UUID potId) {
        return scoped(familyId, potId).map(SavingPotPersistenceAdapter::result);
    }

    @Override
    public List<SavingPotResult> list(UUID familyId) {
        return rows.list("familyId = ?1 order by createdAt, id", familyId).stream()
                .map(SavingPotPersistenceAdapter::result).toList();
    }

    @Override
    public boolean existsOther(UUID familyId, String normalizedName, UUID candidateId) {
        return rows.count("familyId = ?1 and lower(trim(name)) = ?2 and id <> ?3",
                familyId, normalizedName, candidateId) > 0;
    }

    @Override
    public long insert(SavingPot.Opening opening) {
        try {
            var row = new SavingPotJpaEntity(opening.pot());
            rows.persistAndFlush(row);
            opening.movement().ifPresent(m -> rows.append(new SavingPotMovementJpaEntity(m, row.version)));
            return row.version;
        } catch (RuntimeException failure) {
            throw SavingPotFailures.translate(failure);
        }
    }

    @Override
    public long update(SavingPot pot, long expectedVersion) {
        return save(pot, expectedVersion, null);
    }

    @Override
    public long changeBalance(SavingPot.BalanceChange change, long expectedVersion) {
        return save(change.pot(), expectedVersion, change.movement());
    }

    private long save(SavingPot pot, long expectedVersion, SavingPotMovement movement) {
        try {
            var row = scoped(pot.familyGroupId(), pot.id()).orElseThrow(() -> new SavingPotException(NOT_FOUND));
            if (row.status == SavingPotStatus.ARCHIVED) throw new SavingPotException(ARCHIVED);
            if (row.version != expectedVersion) throw new SavingPotException(STALE_VERSION);
            if (movement != null && !pot.id().equals(movement.savingPotId())) throw new SavingPotException(CONFLICT);
            row.apply(pot);
            rows.flush();
            if (movement != null) rows.append(new SavingPotMovementJpaEntity(movement, row.version));
            return row.version;
        } catch (RuntimeException failure) {
            throw SavingPotFailures.translate(failure);
        }
    }

    @Override
    public List<SavingPotMovement> history(UUID familyId, UUID potId) {
        return rows.getEntityManager().createQuery("""
                select m from SavingPotMovementJpaEntity m join SavingPotJpaEntity p on p.id = m.potId
                where p.familyId = :family and m.potId = :pot order by m.potVersion
                """, SavingPotMovementJpaEntity.class)
                .setParameter("family", familyId).setParameter("pot", potId)
                .getResultList().stream().map(SavingPotMovementJpaEntity::toDomain).toList();
    }
}
