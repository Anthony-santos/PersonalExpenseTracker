package com.expensetracker.savingpot.persistence;

import com.expensetracker.savingpot.domain.SavingPot;
import com.expensetracker.savingpot.domain.SavingPotStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "saving_pots")
public class SavingPotJpaEntity {
    @Id UUID id;
    @Column(name = "family_group_id", nullable = false, updatable = false)
    UUID familyId;
    @Column(nullable = false, columnDefinition = "text")
    String name;
    @Column(name = "current_balance", nullable = false, precision = 19, scale = 2)
    BigDecimal balance;
    @Column(name = "target_amount", precision = 19, scale = 2)
    BigDecimal target;
    @Column(name = "created_by", nullable = false, updatable = false)
    UUID creator;
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    SavingPotStatus status;
    @Version
    long version = 1;

    protected SavingPotJpaEntity() {}

    SavingPotJpaEntity(SavingPot pot) {
        id = pot.id();
        familyId = pot.familyGroupId();
        creator = pot.createdBy();
        createdAt = pot.createdAt();
        apply(pot);
    }

    void apply(SavingPot pot) {
        name = pot.name();
        balance = pot.currentBalance();
        target = pot.targetAmount();
        updatedAt = pot.updatedAt();
        status = pot.status();
    }

    SavingPot toDomain() {
        return new SavingPot(id, familyId, name, balance, target, creator, createdAt, updatedAt, status);
    }
}
