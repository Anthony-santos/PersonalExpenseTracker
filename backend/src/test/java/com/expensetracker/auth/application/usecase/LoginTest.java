package com.expensetracker.auth.application.usecase;

import com.expensetracker.auth.application.exception.AuthenticationFailureException;
import com.expensetracker.auth.application.exception.InvalidCredentialsException;
import com.expensetracker.auth.application.model.IssuedAccessToken;
import com.expensetracker.auth.application.model.LoginCommand;
import com.expensetracker.auth.application.model.UserCredentials;
import com.expensetracker.auth.application.port.AccessTokenIssuer;
import com.expensetracker.auth.application.port.PasswordVerifier;
import com.expensetracker.auth.application.port.UserCredentialsReader;
import com.expensetracker.user.domain.Email;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginTest {
    private static final Email EMAIL = new Email("ada@example.org");
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String HASH = "stored-hash";
    private static final String DUMMY = "dummy-hash";
    private static final String PASSWORD = "  synthetic password  ";
    private static final LoginCommand COMMAND = new LoginCommand(" ADA@Example.ORG ", PASSWORD);

    @Mock UserCredentialsReader reader;
    @Mock PasswordVerifier verifier;
    @Mock AccessTokenIssuer issuer;
    private LoginUseCase login;

    @BeforeEach
    void setUp() {
        login = new Login(reader, verifier, issuer);
    }

    private void existingAccount() {
        when(reader.findByEmail(EMAIL)).thenReturn(Optional.of(new UserCredentials(USER_ID, HASH)));
    }

    @Test
    void normalizesEmailPreservesPasswordAndIssuesForTheVerifiedAccount() {
        existingAccount();
        when(verifier.matches(PASSWORD, HASH)).thenReturn(true);
        when(issuer.issue(USER_ID)).thenReturn(new IssuedAccessToken("synthetic-token", 1800));

        var result = login.execute(COMMAND);

        var order = inOrder(reader, verifier, issuer);
        order.verify(reader).findByEmail(EMAIL);
        order.verify(verifier).matches(PASSWORD, HASH);
        order.verify(issuer).issue(USER_ID);
        verifyNoMoreInteractions(reader, verifier, issuer);
        assertEquals("synthetic-token", result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(1800, result.expiresIn());
    }

    @Test
    void incorrectPasswordAndMissingAccountGiveIdenticalFailures() {
        when(reader.findByEmail(EMAIL)).thenReturn(Optional.of(new UserCredentials(USER_ID, HASH)))
                .thenReturn(Optional.empty());
        when(verifier.dummyHash()).thenReturn(DUMMY);

        var wrong = assertThrows(InvalidCredentialsException.class, () -> login.execute(COMMAND));
        var absent = assertThrows(InvalidCredentialsException.class, () -> login.execute(COMMAND));

        assertEquals(wrong.toString(), absent.toString());
        assertEquals("Invalid email or password", wrong.getMessage());
        assertNull(wrong.getCause());
        assertNull(absent.getCause());
        verify(verifier).matches(PASSWORD, HASH);
        verify(verifier).dummyHash();
        verify(verifier).matches(PASSWORD, DUMMY);
        verifyNoMoreInteractions(verifier);
        verifyNoInteractions(issuer);
    }

    @Test
    void matchingTheDummyHashCannotAuthenticate() {
        when(reader.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(verifier.dummyHash()).thenReturn(DUMMY);
        when(verifier.matches(PASSWORD, DUMMY)).thenReturn(true);
        assertThrows(InvalidCredentialsException.class, () -> login.execute(COMMAND));
        verifyNoInteractions(issuer);
    }

    static Stream<String> verifiablePasswords() {
        return Stream.of("short", "a".repeat(72), "é".repeat(36), "😀".repeat(18));
    }

    @ParameterizedTest(name = "verifiable password case {index}")
    @MethodSource("verifiablePasswords")
    void delegatesWithoutEnforcingRegistrationMinimumOrTruncating(String password) {
        existingAccount();
        var command = new LoginCommand(EMAIL.value(), password);
        assertThrows(InvalidCredentialsException.class, () -> login.execute(command));
        verify(verifier).matches(password, HASH);
        verifyNoInteractions(issuer);
    }

    static Stream<LoginCommand> invalidInputs() {
        return Stream.of(null, new LoginCommand(null, PASSWORD), new LoginCommand(" ", PASSWORD),
                new LoginCommand("bad-email", PASSWORD), new LoginCommand(EMAIL.value(), null),
                new LoginCommand(EMAIL.value(), ""), new LoginCommand(EMAIL.value(), " \t "),
                new LoginCommand(EMAIL.value(), "a".repeat(73)),
                new LoginCommand(EMAIL.value(), "é".repeat(36) + "a"),
                new LoginCommand(EMAIL.value(), "\uD800"));
    }

    @ParameterizedTest
    @MethodSource("invalidInputs")
    void invalidInputsStopBeforeLookup(LoginCommand input) {
        var failure = assertThrows(IllegalArgumentException.class, () -> login.execute(input));
        assertFalse(failure.toString().contains(PASSWORD));
        verifyNoInteractions(reader, verifier, issuer);
    }

    @Test
    void lookupFailureIsNotAnUnknownAccount() {
        when(reader.findByEmail(EMAIL)).thenThrow(new IllegalStateException(HASH));
        assertSanitizedFailure();
        verifyNoInteractions(verifier, issuer);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void realAndDummyVerificationFailuresAreOperationalErrors(boolean known) {
        if (known) {
            existingAccount();
        } else {
            when(reader.findByEmail(EMAIL)).thenReturn(Optional.empty());
            when(verifier.dummyHash()).thenReturn(DUMMY);
        }
        when(verifier.matches(PASSWORD, known ? HASH : DUMMY)).thenThrow(new IllegalArgumentException(PASSWORD));
        assertSanitizedFailure();
        verifyNoInteractions(issuer);
    }

    @Test
    void missingDummyHashFailsClosed() {
        when(reader.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(verifier.dummyHash()).thenReturn(" ");
        assertSanitizedFailure();
        verify(verifier, never()).matches(any(), any());
        verifyNoInteractions(issuer);
    }

    @Test
    void issuerFailureIsSanitizedWithoutRetrying() {
        existingAccount();
        when(verifier.matches(PASSWORD, HASH)).thenReturn(true);
        when(issuer.issue(USER_ID)).thenThrow(new IllegalStateException("sensitive-token"));
        assertSanitizedFailure();
        verify(issuer).issue(USER_ID);
    }

    private void assertSanitizedFailure() {
        var failure = assertThrows(AuthenticationFailureException.class, () -> login.execute(COMMAND));
        assertEquals("Authentication could not be completed", failure.getMessage());
        assertNull(failure.getCause());
        assertEquals(0, failure.getSuppressed().length);
    }
}
