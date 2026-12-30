package com.expensetracker.user.persistence;

import com.expensetracker.user.application.exception.DuplicateEmailException;
import com.expensetracker.user.application.port.UserRepository;
import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.hibernate.exception.ConstraintViolationException;
import org.postgresql.util.PSQLException;

import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class UserPersistenceAdapter implements UserRepository {
    private final UserPanacheRepository repository;

    public UserPersistenceAdapter(UserPanacheRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Optional<User> findById(UUID id) {
        return repository.findByIdOptional(id).map(UserMapper::toDomain);
    }

    @Override
    public boolean existsByEmail(Email email) {
        return repository.count("email = ?1", email.value()) > 0;
    }

    @Override
    public void save(User user) {
        try {
            repository.persistAndFlush(UserMapper.toEntity(user));
        } catch (RuntimeException failure) {
            if (isDuplicateEmail(failure)) {
                throw new DuplicateEmailException();
            }
            throw failure;
        }
    }

    // Commit can surface the same violation after save returns.
    public static boolean isDuplicateEmail(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && "23505".equals(violation.getSQLState())
                    && UserJpaEntity.EMAIL_CONSTRAINT.equals(violation.getConstraintName())) {
                return true;
            }
            if (cause instanceof PSQLException postgres && "23505".equals(postgres.getSQLState())) {
                var error = postgres.getServerErrorMessage();
                if (error != null && UserJpaEntity.EMAIL_CONSTRAINT.equals(error.getConstraint())) {
                    return true;
                }
            }
        }
        return false;
    }
}
