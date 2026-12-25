package com.expensetracker.user.application.usecase;

import com.expensetracker.user.application.RegistrationPasswordPolicy;
import com.expensetracker.user.application.exception.DuplicateEmailException;
import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.model.RegisterUserResult;
import com.expensetracker.user.application.port.PasswordHasher;
import com.expensetracker.user.application.port.UserRepository;

import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

public final class RegisterUser implements RegisterUserUseCase {
    private final UserRepository users;
    private final PasswordHasher hasher;
    private final Clock clock;

    public RegisterUser(UserRepository users, PasswordHasher hasher, Clock clock) {
        this.users = Objects.requireNonNull(users);
        this.hasher = Objects.requireNonNull(hasher);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public RegisterUserResult execute(RegisterUserCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("Registration data is required");
        }
        String name = command.name() == null ? null : command.name().strip();
        User.validateName(name);
        Email email = new Email(command.email());
        RegistrationPasswordPolicy.validate(command.password());

        try {
            if (users.existsByEmail(email)) {
                throw new DuplicateEmailException();
            }
            String hash = hasher.hash(command.password());
            User user = new User(UUID.randomUUID(), name, email, hash, clock.instant());
            users.save(user);
            return new RegisterUserResult(user.id(), user.name(), email.value(), user.createdAt());
        } catch (DuplicateEmailException duplicate) {
            throw duplicate;
        } catch (RuntimeException failure) {
            // Adapter exception messages and causes may contain credentials or bound parameters.
            throw new IllegalStateException("Registration failed");
        }
    }
}
