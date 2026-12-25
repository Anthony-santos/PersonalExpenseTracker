package com.expensetracker.user.application.port;

import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository {
    Optional<User> findById(UUID id);

    boolean existsByEmail(Email email);

    /**
     * Insert a new user. Translate email uniqueness violations to DuplicateEmailException,
     * including those detected by the outer transaction boundary at commit.
     */
    void save(User user);
}
