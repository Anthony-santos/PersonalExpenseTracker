package com.expensetracker.user.domain;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public final class User {
    private static final Pattern BCRYPT_HASH = Pattern.compile(
            "[$]2[aby][$](?:0[4-9]|[12][0-9]|3[01])[$][./A-Za-z0-9]{53}");

    private final UUID id;
    private final String name;
    private final Email email;
    private final String passwordHash;
    private final Instant createdAt;

    public User(UUID id, String name, Email email, String passwordHash, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "User ID is required");
        this.email = Objects.requireNonNull(email, "Email is required");
        this.createdAt = Objects.requireNonNull(createdAt, "Creation time is required");
        validateName(name);
        if (passwordHash == null || !BCRYPT_HASH.matcher(passwordHash).matches()) {
            throw new IllegalArgumentException("A BCrypt password hash is required");
        }
        this.name = name;
        this.passwordHash = passwordHash;
    }

    public static void validateName(String name) {
        if (name == null || name.isBlank() || name.codePointCount(0, name.length()) > 100) {
            throw new IllegalArgumentException("Name must be nonblank and at most 100 characters");
        }
        if (name.indexOf('\0') >= 0 || !StandardCharsets.UTF_8.newEncoder().canEncode(name)) {
            throw new IllegalArgumentException("Name must be valid text without null characters");
        }
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Email email() {
        return email;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public Instant createdAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "User[id=" + id + "]";
    }
}
