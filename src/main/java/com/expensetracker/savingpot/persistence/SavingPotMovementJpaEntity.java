package com.expensetracker.savingpot.persistence;

import com.expensetracker.savingpot.domain.SavingPotMovement;
import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "saving_pot_movements")
public class SavingPotMovementJpaEntity {
    @Id UUID id;
    @Column(name = "saving_pot_id", nullable = false)
    UUID potId;
    @Column(name = "pot_version", nullable = false)
    long potVersion;
    @Column(name = "previous_balance", nullable = false, precision = 19, scale = 2)
    BigDecimal previous;
    @Column(name = "new_balance", nullable = false, precision = 19, scale = 2)
    BigDecimal balance;
    @Column(name = "amount_changed", nullable = false, precision = 19, scale = 2)
    BigDecimal delta;
    @Column(columnDefinition = "text")
    String description;
    @Column(name = "created_by", nullable = false)
    UUID actor;
    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    protected SavingPotMovementJpaEntity() {}

    SavingPotMovementJpaEntity(SavingPotMovement movement, long version) {
        id = movement.id();
        potId = movement.savingPotId();
        potVersion = version;
        previous = movement.previousBalance();
        balance = movement.newBalance();
        delta = movement.amountChanged();
        description = movement.description();
        actor = movement.createdBy();
        createdAt = movement.createdAt();
    }

    SavingPotMovement toDomain() {
        var movement = new SavingPotMovement(id, potId, previous, balance, description, actor, createdAt);
        if (movement.amountChanged().compareTo(delta) != 0) throw new IllegalStateException("Invalid stored delta");
        return movement;
    }
}
