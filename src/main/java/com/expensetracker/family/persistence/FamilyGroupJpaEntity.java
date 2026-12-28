package com.expensetracker.family.persistence;

import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyGroupStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "family_groups")
public class FamilyGroupJpaEntity {
    @Id
    UUID id;

    @Column(name = "name", nullable = false, columnDefinition = "text")
    String name;

    @Column(name = "created_by", nullable = false, updatable = false)
    UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    FamilyGroupStatus status;

    protected FamilyGroupJpaEntity() {}

    FamilyGroupJpaEntity(FamilyGroup value) {
        id = value.id();
        name = value.name();
        createdBy = value.createdBy();
        createdAt = value.createdAt();
        updatedAt = value.updatedAt();
        status = value.status();
    }

    FamilyGroup toDomain() {
        return new FamilyGroup(id, name, createdBy, createdAt, updatedAt, status);
    }
}
