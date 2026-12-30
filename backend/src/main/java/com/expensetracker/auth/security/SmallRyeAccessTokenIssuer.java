package com.expensetracker.auth.security;

import com.expensetracker.auth.application.exception.AuthenticationFailureException;
import com.expensetracker.auth.application.model.IssuedAccessToken;
import com.expensetracker.auth.application.port.AccessTokenIssuer;
import io.smallrye.jwt.algorithm.SignatureAlgorithm;
import io.smallrye.jwt.build.Jwt;
import io.smallrye.jwt.util.KeyUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.time.Clock;
import java.util.UUID;

@ApplicationScoped
public class SmallRyeAccessTokenIssuer implements AccessTokenIssuer {
    private final SecretKey key;
    private final String issuer;
    private final String audience;
    private final Clock clock;

    @Inject
    SmallRyeAccessTokenIssuer(
            @ConfigProperty(name = "smallrye.jwt.sign.key.location") String keyLocation,
            @ConfigProperty(name = "smallrye.jwt.new-token.issuer") String issuer,
            @ConfigProperty(name = "smallrye.jwt.new-token.audience") String audience) {
        this(keyLocation, issuer, audience, Clock.systemUTC());
    }

    SmallRyeAccessTokenIssuer(String keyLocation, String issuer, String audience, Clock clock) {
        if (issuer == null || issuer.isBlank() || audience == null || audience.isBlank()) {
            throw new AuthenticationFailureException();
        }
        try {
            var signingKey = KeyUtils.readSigningKey(keyLocation, null, SignatureAlgorithm.HS256);
            if (!(signingKey instanceof SecretKey secret) || secret.getEncoded().length < 32) {
                throw new AuthenticationFailureException();
            }
            this.key = secret;
        } catch (IOException | RuntimeException failure) {
            throw new AuthenticationFailureException();
        }
        this.issuer = issuer;
        this.audience = audience;
        this.clock = clock;
    }

    @Override
    public IssuedAccessToken issue(UUID userId) {
        try {
            long issuedAt = clock.instant().getEpochSecond();
            long expiresAt = issuedAt + IssuedAccessToken.LIFETIME.toSeconds();
            String token = Jwt.claims().subject(userId.toString()).issuer(issuer).audience(audience)
                    .issuedAt(issuedAt).expiresAt(expiresAt)
                    .jws().algorithm(SignatureAlgorithm.HS256).sign(key);
            return new IssuedAccessToken(token, expiresAt - issuedAt);
        } catch (RuntimeException failure) {
            throw new AuthenticationFailureException();
        }
    }
}
