package com.expensetracker.savingpot.persistence;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class SavingPotPanacheRepository implements PanacheRepositoryBase<SavingPotJpaEntity, UUID> {
    void append(SavingPotMovementJpaEntity row) {
        getEntityManager().persist(row);
        flush();
    }
}
