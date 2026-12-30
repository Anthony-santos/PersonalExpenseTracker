package com.expensetracker.user.persistence;

import com.expensetracker.auth.application.model.UserCredentials;
import com.expensetracker.auth.application.port.UserCredentialsReader;
import com.expensetracker.user.domain.Email;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.Optional;

@ApplicationScoped
public class UserCredentialsReaderAdapter implements UserCredentialsReader {
    private final UserPanacheRepository users;

    public UserCredentialsReaderAdapter(UserPanacheRepository users) {
        this.users = users;
    }

    @Override
    @Transactional
    public Optional<UserCredentials> findByEmail(Email email) {
        return users.find("email = ?1", email.value()).singleResultOptional()
                .map(row -> new UserCredentials(row.id, row.passwordHash));
    }
}
