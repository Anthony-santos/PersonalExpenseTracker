package com.expensetracker.shared.controller;

import io.quarkus.security.UnauthorizedException;
import jakarta.enterprise.context.RequestScoped;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.Clock;
import java.util.UUID;

@RequestScoped
public class AuthenticatedUser {
    private final JsonWebToken token;
    private final Clock clock;

    public AuthenticatedUser(JsonWebToken token, Clock clock) {
        this.token = token;
        this.clock = clock;
    }

    public UUID id() {
        // SmallRye JWT 4.6.4 retains its default grace when configured with zero skew.
        long now = clock.instant().getEpochSecond();
        Object expiration = token.getClaim("exp");
        Object notBefore = token.getClaim("nbf");
        if (!(expiration instanceof Number exp) || exp.longValue() <= now
                || (notBefore != null && (!(notBefore instanceof Number nbf) || nbf.longValue() > now))) {
            throw new UnauthorizedException();
        }
        Object subject = token.getClaim("sub");
        if (!(subject instanceof String value) || value.length() != 36) {
            throw new UnauthorizedException();
        }
        try {
            UUID id = UUID.fromString(value);
            if (!id.toString().equalsIgnoreCase(value)) {
                throw new UnauthorizedException();
            }
            return id;
        } catch (IllegalArgumentException invalid) {
            throw new UnauthorizedException();
        }
    }
}
