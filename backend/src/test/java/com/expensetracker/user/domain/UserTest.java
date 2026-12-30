package com.expensetracker.user.domain;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {
    private static final UUID ID = UUID.randomUUID();
    private static final Email EMAIL = new Email("demo@example.org");
    private static final Instant CREATED_AT = Instant.parse("2026-12-25T12:00:00Z");
    private static final String HASH = "$2b$12$" + ".".repeat(53);

    @Test
    void retainsAllRequiredAttributes() {
        User user = new User(ID, "Ana Silva", EMAIL, HASH, CREATED_AT);
        assertEquals(ID, user.id());
        assertEquals("Ana Silva", user.name());
        assertEquals(EMAIL, user.email());
        assertEquals(HASH, user.passwordHash());
        assertEquals(CREATED_AT, user.createdAt());
        assertEquals("User[id=" + ID + "]", user.toString());
    }

    @Test
    void rejectsMissingIdentityEmailOrCreationTime() {
        assertThrows(NullPointerException.class, () -> new User(null, "Ana", EMAIL, HASH, CREATED_AT));
        assertThrows(NullPointerException.class, () -> new User(ID, "Ana", null, HASH, CREATED_AT));
        assertThrows(NullPointerException.class, () -> new User(ID, "Ana", EMAIL, HASH, null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n", "\u2003"})
    void rejectsMissingOrBlankName(String name) {
        assertThrows(IllegalArgumentException.class, () -> new User(ID, name, EMAIL, HASH, CREATED_AT));
    }

    @Test
    void countsUnicodeCharactersAtNameBoundaries() {
        String maximum = "a".repeat(99) + "𐐀";
        assertEquals("A", new User(ID, "A", EMAIL, HASH, CREATED_AT).name());
        assertEquals(maximum, new User(ID, maximum, EMAIL, HASH, CREATED_AT).name());
        assertThrows(IllegalArgumentException.class,
                () -> new User(ID, maximum + "x", EMAIL, HASH, CREATED_AT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A\0B", "A\uD800B"})
    void rejectsNamesThatCannotRoundTripAsText(String name) {
        assertThrows(IllegalArgumentException.class, () -> new User(ID, name, EMAIL, HASH, CREATED_AT));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "synthetic-plaintext", "$2b$12$short"})
    void rejectsMissingOrUnencodedCredentialsWithoutEchoingInput(String input) {
        var error = assertThrows(IllegalArgumentException.class,
                () -> new User(ID, "Ana", EMAIL, input, CREATED_AT));
        assertEquals("A BCrypt password hash is required", error.getMessage());
    }

    @Test
    void rejectsInvalidCostOrEncoding() {
        for (String invalid : new String[]{HASH.replace("12", "03"), HASH.replace("12", "32"),
                HASH + ".", HASH.replace('.', '!')}) {
            assertThrows(IllegalArgumentException.class, () -> new User(ID, "Ana", EMAIL, invalid, CREATED_AT));
        }
    }
}
