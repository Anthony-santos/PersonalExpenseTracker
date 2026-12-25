package com.expensetracker.auth.application.usecase;

import com.expensetracker.auth.application.exception.AuthenticationFailureException;
import com.expensetracker.auth.application.exception.InvalidCredentialsException;
import com.expensetracker.auth.application.model.LoginCommand;
import com.expensetracker.auth.application.model.LoginResult;
import com.expensetracker.auth.application.model.UserCredentials;
import com.expensetracker.auth.application.port.AccessTokenIssuer;
import com.expensetracker.auth.application.port.PasswordVerifier;
import com.expensetracker.auth.application.port.UserCredentialsReader;
import com.expensetracker.user.domain.Email;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class Login implements LoginUseCase {
    private final UserCredentialsReader credentials;
    private final PasswordVerifier verifier;
    private final AccessTokenIssuer issuer;

    public Login(UserCredentialsReader credentials, PasswordVerifier verifier, AccessTokenIssuer issuer) {
        this.credentials = Objects.requireNonNull(credentials);
        this.verifier = Objects.requireNonNull(verifier);
        this.issuer = Objects.requireNonNull(issuer);
    }

    @Override
    public LoginResult execute(LoginCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("Login data is required");
        }
        Email email = new Email(command.email());
        String password = command.password();
        if (password == null || password.isBlank() || password.length() > 72
                || !StandardCharsets.UTF_8.newEncoder().canEncode(password)
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Invalid password input");
        }

        UUID userId = authenticate(email, password).orElseThrow(InvalidCredentialsException::new);
        try {
            return new LoginResult(issuer.issue(userId));
        } catch (RuntimeException failure) {
            throw new AuthenticationFailureException();
        }
    }

    private Optional<UUID> authenticate(Email email, String password) {
        try {
            var account = credentials.findByEmail(email);
            String hash = account.map(UserCredentials::passwordHash).orElseGet(verifier::dummyHash);
            if (hash == null || hash.isBlank()) {
                throw new IllegalStateException("Missing verification hash");
            }
            boolean matches = verifier.matches(password, hash);
            return matches ? account.map(UserCredentials::userId) : Optional.empty();
        } catch (RuntimeException failure) {
            // Port failures can include bound credentials. Do not retain their messages or causes.
            throw new AuthenticationFailureException();
        }
    }
}
