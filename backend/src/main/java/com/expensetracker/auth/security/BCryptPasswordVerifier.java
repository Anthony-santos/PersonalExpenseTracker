package com.expensetracker.auth.security;

import com.expensetracker.auth.application.exception.AuthenticationFailureException;
import com.expensetracker.auth.application.port.PasswordVerifier;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Pattern;

@Startup
@ApplicationScoped
public class BCryptPasswordVerifier implements PasswordVerifier {
    private static final Pattern ENCODED = Pattern.compile(
            "[$]2[aby][$](?:0[4-9]|[12][0-9]|3[01])[$][./A-Za-z0-9]{53}");
    private final String dummy = BcryptUtil.bcryptHash(UUID.randomUUID().toString(), BCryptPasswordHasher.COST);

    @Override
    public String dummyHash() {
        return dummy;
    }

    @Override
    public boolean matches(String password, String passwordHash) {
        if (password == null || password.length() > 72 || !StandardCharsets.UTF_8.newEncoder().canEncode(password)
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Invalid password input");
        }
        if (passwordHash == null || !ENCODED.matcher(passwordHash).matches()) {
            throw new AuthenticationFailureException();
        }
        try {
            return BcryptUtil.matches(password, passwordHash);
        } catch (RuntimeException failure) {
            throw new AuthenticationFailureException();
        }
    }
}
