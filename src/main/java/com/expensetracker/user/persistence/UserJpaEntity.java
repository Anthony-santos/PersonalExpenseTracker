package com.expensetracker.user.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(
        name = UserJpaEntity.EMAIL_CONSTRAINT, columnNames = "email"))
public class UserJpaEntity {
    static final String EMAIL_CONSTRAINT = "users_email_unique";

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    UUID id;

    @Column(name = "name", nullable = false, length = 100)
    String name;

    @Column(name = "email", nullable = false, length = 254)
    String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    protected UserJpaEntity() {
    }
}
