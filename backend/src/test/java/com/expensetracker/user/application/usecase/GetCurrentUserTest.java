package com.expensetracker.user.application.usecase;

import com.expensetracker.user.application.exception.UserNotFoundException;
import com.expensetracker.user.application.model.GetCurrentUserResult;
import com.expensetracker.user.application.port.UserRepository;
import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GetCurrentUserTest {
    private final UserRepository users = mock(UserRepository.class);
    private final GetCurrentUser profiles = new GetCurrentUser(users);
    private final User user = new User(UUID.randomUUID(), "Ada", new Email("Ada@example.org"),
            "$2b$12$" + ".".repeat(53), Instant.EPOCH);

    @Test
    void returnsOnlyPublicFieldsForRequestedId() {
        when(users.findById(user.id())).thenReturn(Optional.of(user));
        var result = profiles.execute(user.id());
        verify(users).findById(user.id());
        assertEquals(new GetCurrentUserResult(user.id(), "Ada", "ada@example.org", Instant.EPOCH), result);
        assertEquals(4, result.getClass().getRecordComponents().length);
        assertEquals("GetCurrentUserResult[id=" + user.id() + "]", result.toString());
    }

    @Test
    void rejectsAbsentIdentityBeforeLookup() {
        assertThrows(NullPointerException.class, () -> profiles.execute(null));
        verifyNoInteractions(users);
    }

    @Test
    void distinguishesMissingUser() {
        when(users.findById(user.id())).thenReturn(Optional.empty());
        assertThrows(UserNotFoundException.class, () -> profiles.execute(user.id()));
    }

    @Test
    void refusesAnotherUsersRecord() {
        UUID requested = UUID.randomUUID();
        when(users.findById(requested)).thenReturn(Optional.of(user));
        assertThrows(IllegalStateException.class, () -> profiles.execute(requested));
    }

    @Test
    void stripsRepositoryDiagnostics() {
        when(users.findById(user.id())).thenThrow(new IllegalArgumentException("private row"));
        var failure = assertThrows(IllegalStateException.class, () -> profiles.execute(user.id()));
        assertEquals("Profile lookup failed", failure.getMessage());
        assertNull(failure.getCause());
    }
}
