package com.expensetracker.transaction.persistence;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.shared.domain.TransactionType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class TransactionJpaEntity {
    @Id
    UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 16)
    FinancialScope scope;

    @Column(name = "user_id", updatable = false)
    UUID userId;

    @Column(name = "family_group_id", updatable = false)
    UUID familyGroupId;

    @Column(name = "category_id", nullable = false)
    UUID categoryId;

    @Column(nullable = false, length = 255)
    String description;

    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    TransactionType type;

    @Column(name = "date", nullable = false)
    LocalDate entryDate;

    @Column(name = "created_by", nullable = false, updatable = false)
    UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;
}
