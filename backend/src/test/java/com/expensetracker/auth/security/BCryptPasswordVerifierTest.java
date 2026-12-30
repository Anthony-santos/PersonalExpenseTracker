package com.expensetracker.auth.security;

import com.expensetracker.auth.application.exception.AuthenticationFailureException;
import com.expensetracker.auth.application.exception.InvalidCredentialsException;
import com.expensetracker.auth.application.model.LoginCommand;
import com.expensetracker.auth.application.model.UserCredentials;
import com.expensetracker.auth.application.port.AccessTokenIssuer;
import com.expensetracker.auth.application.usecase.Login;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BCryptPasswordVerifierTest {
    private static final BCryptPasswordVerifier VERIFIER = new BCryptPasswordVerifier();
    private static final String PASSWORD = "  synthetic sample  ";
    private static final String HASH = new BCryptPasswordHasher().hash(PASSWORD);

    @Test
    void verifiesRegistrationHashesWithoutChangingWhitespace() {
        assertTrue(VERIFIER.matches(PASSWORD, HASH));
        assertFalse(VERIFIER.matches(PASSWORD.strip(), HASH));
    }

    @Test
    void verifiesAtByteLimitAndRejectsLongerOrMalformedInput() {
        String maximum = "é".repeat(36);
        String hash = new BCryptPasswordHasher().hash(maximum);
        assertTrue(VERIFIER.matches(maximum, hash));
        assertThrows(IllegalArgumentException.class, () -> VERIFIER.matches(maximum + "x", hash));
        assertThrows(IllegalArgumentException.class, () -> VERIFIER.matches("bad\uD800", hash));
    }

    @Test
    void reusesAValidDummyAtTheRegistrationCost() {
        String dummy = VERIFIER.dummyHash();
        assertSame(dummy, VERIFIER.dummyHash());
        assertTrue(dummy.regionMatches(4, HASH, 4, 2));
        assertFalse(VERIFIER.matches(PASSWORD, dummy));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "invalid", "$2b$12$short"})
    void invalidHashIsASanitizedOperationalFailure(String hash) {
        var error = assertThrows(AuthenticationFailureException.class, () -> VERIFIER.matches(PASSWORD, hash));
        assertNull(error.getCause());
        assertEquals("Authentication could not be completed", error.getMessage());
    }

    @Test
    void noFailedLoginCanReachIssuer() {
        var issuer = mock(AccessTokenIssuer.class);
        var command = new LoginCommand("ada@example.org", "wrong password");
        var unknown = new Login(email -> Optional.empty(), VERIFIER, issuer);
        var existing = new Login(email -> Optional.of(new UserCredentials(UUID.randomUUID(), HASH)), VERIFIER, issuer);
        var corrupt = new Login(email -> Optional.of(new UserCredentials(UUID.randomUUID(), "invalid")), VERIFIER, issuer);

        assertThrows(InvalidCredentialsException.class, () -> unknown.execute(command));
        assertThrows(InvalidCredentialsException.class, () -> existing.execute(command));
        assertThrows(AuthenticationFailureException.class, () -> corrupt.execute(command));
        verifyNoInteractions(issuer);
    }
}
