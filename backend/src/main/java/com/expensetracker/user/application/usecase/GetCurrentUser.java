package com.expensetracker.user.application.usecase;

import com.expensetracker.user.application.exception.UserNotFoundException;
import com.expensetracker.user.application.model.GetCurrentUserResult;
import com.expensetracker.user.application.port.UserRepository;
import com.expensetracker.user.domain.User;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class GetCurrentUser implements GetCurrentUserUseCase {
    private final UserRepository users;

    public GetCurrentUser(UserRepository users) {
        this.users = Objects.requireNonNull(users);
    }

    @Override
    public GetCurrentUserResult execute(UUID userId) {
        Objects.requireNonNull(userId, "User ID is required");
        Optional<User> found;
        try {
            found = users.findById(userId);
        } catch (RuntimeException failure) {
            throw new IllegalStateException("Profile lookup failed");
        }
        User user = found.orElseThrow(UserNotFoundException::new);
        if (!userId.equals(user.id())) {
            throw new IllegalStateException("Profile lookup failed");
        }
        return new GetCurrentUserResult(user.id(), user.name(), user.email().value(), user.createdAt());
    }
}
