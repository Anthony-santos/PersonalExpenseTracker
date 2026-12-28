package com.expensetracker.transaction.persistence;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class TransactionPanacheRepository implements PanacheRepositoryBase<TransactionJpaEntity, UUID> {
}
