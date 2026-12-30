package com.expensetracker.user.persistence;

import com.expensetracker.auth.application.model.UserCredentials;
import com.expensetracker.user.domain.Email;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserCredentialsReaderAdapterTest {
    @Mock UserPanacheRepository users;
    @Mock PanacheQuery<UserJpaEntity> query;
    private final Email email = new Email("  Ada@EXAMPLE.org ");

    @Test
    void bindsNormalizedEmailAndReturnsOnlyCredentials() {
        var row = new UserJpaEntity();
        row.id = UUID.randomUUID();
        row.passwordHash = "synthetic-hash";
        when(users.find("email = ?1", "ada@example.org")).thenReturn(query);
        when(query.singleResultOptional()).thenReturn(Optional.of(row));

        var result = new UserCredentialsReaderAdapter(users).findByEmail(email);
        assertEquals(Optional.of(new UserCredentials(row.id, row.passwordHash)), result);
        verify(users).find("email = ?1", "ada@example.org");
    }

    @Test
    void distinguishesMissingRowsFromQueryFailures() {
        when(users.find("email = ?1", email.value())).thenReturn(query);
        when(query.singleResultOptional()).thenReturn(Optional.empty()).thenThrow(new IllegalStateException());
        var reader = new UserCredentialsReaderAdapter(users);
        assertTrue(reader.findByEmail(email).isEmpty());
        assertThrows(IllegalStateException.class, () -> reader.findByEmail(email));
    }
}
