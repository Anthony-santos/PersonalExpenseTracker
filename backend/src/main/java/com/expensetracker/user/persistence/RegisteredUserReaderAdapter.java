package com.expensetracker.user.persistence;

import com.expensetracker.family.application.port.RegisteredUserReader;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@ApplicationScoped
public class RegisteredUserReaderAdapter implements RegisteredUserReader {
    private final UserPanacheRepository users;

    public RegisteredUserReaderAdapter(UserPanacheRepository users) {
        this.users = users;
    }

    @Override
    public boolean exists(UUID userId) {
        return users.count("id = ?1", userId) != 0;
    }
}
