package com.expensetracker.user.application.usecase;

import com.expensetracker.user.application.exception.DuplicateEmailException;
import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.model.RegisterUserResult;
import com.expensetracker.user.application.port.PasswordHasher;
import com.expensetracker.user.application.port.UserRepository;

import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegisterUserTest {
    private static final Instant NOW = Instant.parse("2026-12-25T13:00:00Z");
    private static final Email EMAIL = new Email("ana@example.org");
    private static final String PASSWORD = "  synthetic test  ";
    private static final String HASH = "$2b$12$" + ".".repeat(53);
    private static final RegisterUserCommand COMMAND =
            new RegisterUserCommand("  Ana Silva  ", " ANA@Example.ORG ", PASSWORD);

    @Mock UserRepository users;
    @Mock PasswordHasher hasher;
    private RegisterUser register;

    @BeforeEach
    void setUp() {
        register = new RegisterUser(users, hasher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void savesNormalizedUserWithGeneratedIdentityAndReturnsOnlyPublicFields() {
        when(hasher.hash(PASSWORD)).thenReturn(HASH);
        var result = register.execute(COMMAND);

        var saved = ArgumentCaptor.forClass(User.class);
        var order = inOrder(users, hasher);
        order.verify(users).existsByEmail(EMAIL);
        order.verify(hasher).hash(PASSWORD);
        order.verify(users).save(saved.capture());
        verifyNoMoreInteractions(users, hasher);
        User user = saved.getValue();
        assertEquals(4, user.id().version());
        assertEquals("Ana Silva", user.name());
        assertEquals(EMAIL, user.email());
        assertEquals(HASH, user.passwordHash());
        assertEquals(NOW, user.createdAt());
        assertEquals(new RegisterUserResult(user.id(), "Ana Silva", EMAIL.value(), NOW), result);
        assertEquals(List.of("id", "name", "email", "createdAt"),
                Arrays.stream(RegisterUserResult.class.getRecordComponents()).map(c -> c.getName()).toList());
        assertEquals("RegisterUserCommand[redacted]", COMMAND.toString());
        assertEquals("RegisterUserResult[id=" + user.id() + "]", result.toString());
    }

    @Test
    void generatesDistinctIdsEvenAtTheSameInstant() {
        when(hasher.hash(PASSWORD)).thenReturn(HASH);
        var first = register.execute(COMMAND);
        var second = register.execute(new RegisterUserCommand("Bo", "bo@example.org", PASSWORD));
        assertNotEquals(first.id(), second.id());
    }

    @Test
    void existingEmailStopsRegistrationBeforeHashing() {
        when(users.existsByEmail(EMAIL)).thenReturn(true);
        var error = assertThrows(DuplicateEmailException.class, () -> register.execute(COMMAND));
        assertEquals("Email is already registered", error.getMessage());
        verify(users).existsByEmail(EMAIL);
        verifyNoMoreInteractions(users, hasher);
    }

    @Test
    void preservesTheSameConflictContractWhenAnotherInsertWins() {
        when(hasher.hash(PASSWORD)).thenReturn(HASH);
        var conflict = new DuplicateEmailException();
        doThrow(conflict).when(users).save(any(User.class));
        assertSame(conflict, assertThrows(DuplicateEmailException.class, () -> register.execute(COMMAND)));
        verify(users).existsByEmail(EMAIL);
        verify(users).save(any(User.class));
    }

    static Stream<RegisterUserCommand> invalidCommands() {
        return Stream.of(null,
                new RegisterUserCommand(null, EMAIL.value(), PASSWORD),
                new RegisterUserCommand(" \t ", EMAIL.value(), PASSWORD),
                new RegisterUserCommand("a".repeat(101), EMAIL.value(), PASSWORD),
                new RegisterUserCommand("Ana", null, PASSWORD),
                new RegisterUserCommand("Ana", " ", PASSWORD),
                new RegisterUserCommand("Ana", "invalid", PASSWORD));
    }

    @ParameterizedTest
    @MethodSource("invalidCommands")
    void rejectsBadRegistrationBeforeCallingPorts(RegisterUserCommand command) {
        var error = assertThrows(IllegalArgumentException.class, () -> register.execute(command));
        assertFalse(error.toString().contains(PASSWORD));
        verifyNoInteractions(users, hasher);
    }

    static Stream<String> invalidPasswords() {
        return Stream.of(" ".repeat(12), "a".repeat(11), "😀".repeat(11), "a".repeat(73),
                "é".repeat(36) + "a", "😀".repeat(18) + "a", "a".repeat(12) + '\uD800');
    }

    @ParameterizedTest(name = "invalid password case {index}")
    @NullAndEmptySource
    @MethodSource("invalidPasswords")
    void rejectsInvalidPasswordsBeforeCallingPorts(String password) {
        var input = new RegisterUserCommand("Ana", EMAIL.value(), password);
        var error = assertThrows(IllegalArgumentException.class, () -> register.execute(input));
        if (password != null && !password.isEmpty()) {
            assertFalse(error.toString().contains(password));
        }
        verifyNoInteractions(users, hasher);
    }

    static Stream<String> validPasswords() {
        return Stream.of("a".repeat(12), "😀".repeat(12), "a".repeat(72), "é".repeat(36), "😀".repeat(18));
    }

    @ParameterizedTest(name = "valid password case {index}")
    @MethodSource("validPasswords")
    void acceptsCharacterAndByteLimitsWithoutTruncation(String password) {
        when(hasher.hash(password)).thenReturn(HASH);
        String name = "a".repeat(100);
        var result = register.execute(new RegisterUserCommand(" " + name + " ", EMAIL.value(), password));
        assertEquals(name, result.name());
        verify(hasher).hash(password);
        verify(users).save(any(User.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "invalid-hash")
    void neverSavesInvalidHasherOutput(String output) {
        when(hasher.hash(PASSWORD)).thenReturn(output);
        assertSafeFailure();
        verify(users, never()).save(any());
    }

    @Test
    void sanitizesHasherFailureAndSkipsPersistence() {
        when(hasher.hash(PASSWORD)).thenThrow(new IllegalArgumentException(PASSWORD));
        assertSafeFailure();
        verify(users, never()).save(any());
    }

    @Test
    void sanitizesRepositoryFailureWithoutMisclassifyingItAsDuplicate() {
        when(hasher.hash(PASSWORD)).thenReturn(HASH);
        doThrow(new IllegalStateException(HASH)).when(users).save(any());
        assertSafeFailure();
    }

    private void assertSafeFailure() {
        var error = assertThrows(IllegalStateException.class, () -> register.execute(COMMAND));
        assertEquals("Registration failed", error.getMessage());
        assertNull(error.getCause());
    }
}
