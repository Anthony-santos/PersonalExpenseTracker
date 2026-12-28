package com.expensetracker.user.persistence;

import com.expensetracker.user.application.exception.DuplicateEmailException;
import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserPersistenceAdapterTest {
    private final User user = new User(UUID.randomUUID(), "Ada", new Email(" ADA@Example.org "),
            "$2b$12$" + ".".repeat(53), Instant.EPOCH);
    private final UserPanacheRepository repository;
    private final UserPersistenceAdapter adapter;

    UserPersistenceAdapterTest(@Mock UserPanacheRepository repository) {
        this.repository = repository;
        adapter = new UserPersistenceAdapter(repository);
    }

    @Test
    void mapsTheRowSelectedById() {
        when(repository.findByIdOptional(user.id())).thenReturn(Optional.of(UserMapper.toEntity(user)));
        var found = adapter.findById(user.id()).orElseThrow();
        verify(repository).findByIdOptional(user.id());
        assertEquals(user.id(), found.id());
        assertEquals(user.name(), found.name());
        assertEquals(user.email(), found.email());
        assertEquals(user.createdAt(), found.createdAt());
    }

    @Test
    void returnsEmptyForMissingRow() {
        when(repository.findByIdOptional(user.id())).thenReturn(Optional.empty());
        assertTrue(adapter.findById(user.id()).isEmpty());
        verify(repository).findByIdOptional(user.id());
    }

    @Test
    void lookupFailureIsNotAnEmptyResult() {
        when(repository.findByIdOptional(user.id())).thenThrow(new PersistenceException());
        assertThrows(PersistenceException.class, () -> adapter.findById(user.id()));
    }

    @Test
    void bindsTheNormalizedEmailAsAQueryParameter() {
        when(repository.count("email = ?1", "ada@example.org")).thenReturn(0L, 1L);
        assertFalse(adapter.existsByEmail(user.email()));
        assertTrue(adapter.existsByEmail(user.email()));
        verify(repository, times(2)).count("email = ?1", "ada@example.org");
    }

    @Test
    void insertsAndFlushesWithTheOriginalIdentityAndCreationTime() {
        adapter.save(user);
        var saved = ArgumentCaptor.forClass(UserJpaEntity.class);
        verify(repository).persistAndFlush(saved.capture());
        verifyNoMoreInteractions(repository);
        assertEquals(user.id(), saved.getValue().id);
        assertEquals(user.createdAt(), saved.getValue().createdAt);
        assertEquals(user.email().value(), saved.getValue().email);
    }

    @Test
    void translatesWrappedEmailConflictWithoutRetainingSensitiveDetails() {
        var violation = new ConstraintViolationException("insert", new SQLException("detail", "23505"),
                "users_email_unique");
        doThrow(new PersistenceException(violation)).when(repository).persistAndFlush(any(UserJpaEntity.class));
        var error = assertThrows(DuplicateEmailException.class, () -> adapter.save(user));
        assertNull(error.getCause());
        assertEquals("Email is already registered", error.getMessage());
    }

    @Test
    void recognizesPostgresConstraintMetadataInsideNestedFailures() {
        var server = new ServerErrorMessage("C23505\0nusers_email_unique\0Mconflict\0");
        var failure = new PersistenceException(new PSQLException(server));
        doThrow(failure).when(repository).persistAndFlush(any(UserJpaEntity.class));
        assertThrows(DuplicateEmailException.class, () -> adapter.save(user));
    }

    @ParameterizedTest
    @CsvSource({"23505,users_pkey", "23505,other_unique", "23514,users_email_normalized",
            "23514,users_email_unique", "23502,users_email_unique", "23505,"})
    void preservesOtherViolationsEvenWhenTheMessageMentionsEmail(String state, String constraint) {
        var failure = new ConstraintViolationException("users_email_unique",
                new SQLException("users_email_unique", state), constraint);
        doThrow(failure).when(repository).persistAndFlush(any(UserJpaEntity.class));
        assertSame(failure, assertThrows(ConstraintViolationException.class, () -> adapter.save(user)));
    }

    @Test
    void neverInfersAConflictFromMessageText() {
        var failure = new PersistenceException("23505 users_email_unique");
        doThrow(failure).when(repository).persistAndFlush(any(UserJpaEntity.class));
        assertSame(failure, assertThrows(PersistenceException.class, () -> adapter.save(user)));
    }
}
