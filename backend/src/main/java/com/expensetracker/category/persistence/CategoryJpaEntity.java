package com.expensetracker.category.persistence;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.shared.domain.TransactionType;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "categories")
public class CategoryJpaEntity {
    @Id
    UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 16)
    FinancialScope scope;

    @Column(name = "user_id", updatable = false)
    UUID userId;

    @Column(name = "family_group_id", updatable = false)
    UUID familyGroupId;

    @Column(nullable = false, length = 100)
    String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    TransactionType type;

    @Column(name = "created_by", nullable = false, updatable = false)
    UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;
}
