package com.expensetracker.family.persistence;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class FamilyInvitationPanacheRepository implements PanacheRepositoryBase<FamilyInvitationJpaEntity, UUID> {
}
