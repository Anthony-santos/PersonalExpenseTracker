package com.expensetracker.auth.application.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LoginModelsTest {
    @Test
    void diagnosticsRedactAllSensitiveFields() {
        var token = new IssuedAccessToken("synthetic-token", 1800);
        assertEquals("LoginCommand[redacted]", new LoginCommand("ada@example.org", "secret").toString());
        assertEquals("UserCredentials[redacted]", new UserCredentials(UUID.randomUUID(), "hash").toString());
        assertEquals("IssuedAccessToken[redacted]", token.toString());
        assertEquals("LoginResult[redacted]", new LoginResult(token).toString());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void rejectsMissingHashAndToken(String value) {
        assertThrows(IllegalArgumentException.class, () -> new UserCredentials(UUID.randomUUID(), value));
        assertThrows(IllegalArgumentException.class, () -> new IssuedAccessToken(value, 1800));
    }

    @Test
    void storedCredentialsRequireIdentity() {
        assertThrows(NullPointerException.class, () -> new UserCredentials(null, "hash"));
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 1799, 1801})
    void rejectsInconsistentLifetimesWithoutEchoingTheToken(long seconds) {
        var error = assertThrows(IllegalArgumentException.class,
                () -> new IssuedAccessToken("synthetic-token", seconds));
        assertFalse(error.toString().contains("synthetic-token"));
    }
}
