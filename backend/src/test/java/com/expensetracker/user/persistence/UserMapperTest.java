package com.expensetracker.user.persistence;

import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserMapperTest {
    @Test
    void roundTripPreservesAllValuesWithoutPrintingCredentials() {
        User user = new User(UUID.randomUUID(), "Ada", new Email(" ADA@Example.org "),
                "$2b$12$" + ".".repeat(53), Instant.parse("2026-12-25T12:00:00.123456Z"));

        UserJpaEntity entity = UserMapper.toEntity(user);
        assertEquals(user.id(), entity.id);
        assertEquals(user.name(), entity.name);
        assertEquals("ada@example.org", entity.email);
        assertEquals(user.passwordHash(), entity.passwordHash);
        assertEquals(user.createdAt(), entity.createdAt);
        assertFalse(entity.toString().contains(entity.passwordHash));
        assertFalse(entity.toString().contains(entity.email));

        User restored = UserMapper.toDomain(entity);
        assertEquals(user.id(), restored.id());
        assertEquals(user.name(), restored.name());
        assertEquals(user.email(), restored.email());
        assertEquals(user.passwordHash(), restored.passwordHash());
        assertEquals(user.createdAt(), restored.createdAt());
    }

    @Test
    void rehydrationEnforcesDomainInvariants() {
        UserJpaEntity entity = new UserJpaEntity();
        entity.id = UUID.randomUUID();
        entity.name = "Ada";
        entity.email = "ada@example.org";
        entity.createdAt = Instant.EPOCH;
        entity.passwordHash = "invalid";
        assertThrows(IllegalArgumentException.class, () -> UserMapper.toDomain(entity));
    }
}
