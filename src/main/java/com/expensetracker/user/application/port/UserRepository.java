package com.expensetracker.user.application.port;

import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;

public interface UserRepository {
    boolean existsByEmail(Email email);

    /**
     * Insert a new user. Translate email uniqueness violations to DuplicateEmailException,
     * including those detected by the outer transaction boundary at commit.
     */
    void save(User user);
}
