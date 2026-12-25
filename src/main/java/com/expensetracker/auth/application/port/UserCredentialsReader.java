package com.expensetracker.auth.application.port;

import com.expensetracker.auth.application.model.UserCredentials;
import com.expensetracker.user.domain.Email;

import java.util.Optional;

public interface UserCredentialsReader {
    /** Return empty only for an absent account. Lookup failures must propagate. */
    Optional<UserCredentials> findByEmail(Email email);
}
