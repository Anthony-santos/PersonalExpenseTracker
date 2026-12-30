package com.expensetracker.auth.security;

import com.expensetracker.auth.application.exception.AuthenticationFailureException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jose4j.jwa.AlgorithmConstraints;
import org.jose4j.jws.JsonWebSignature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SmallRyeAccessTokenIssuerTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-25T12:00:00.999Z"), ZoneOffset.UTC);
    private static final String ISSUER = "test-issuer";
    private static final String AUDIENCE = "test-audience";
    @TempDir Path directory;

    private String writeKey(byte[] key) throws IOException {
        String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(key);
        return Files.writeString(directory.resolve("test.jwk"),
                """
                {"kty":"oct","alg":"HS256","k":"%s"}
                """.formatted(encoded)).toUri().toString();
    }

    @Test
    void signsOnlyExpectedClaimsWithTheExternalKeyAndExactLifetime() throws Exception {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        var issuer = new SmallRyeAccessTokenIssuer(writeKey(key), ISSUER, AUDIENCE, CLOCK);
        UUID user = UUID.randomUUID();
        var issued = issuer.issue(user);
        var signature = new JsonWebSignature();
        signature.setAlgorithmConstraints(new AlgorithmConstraints(AlgorithmConstraints.ConstraintType.PERMIT, "HS256"));
        signature.setCompactSerialization(issued.accessToken());
        signature.setKey(new SecretKeySpec(key, "HmacSHA256"));
        assertTrue(signature.verifySignature());
        assertEquals("HS256", signature.getAlgorithmHeaderValue());

        var claims = new ObjectMapper().readTree(signature.getPayload());
        assertEquals(user.toString(), claims.path("sub").asText());
        assertEquals(ISSUER, claims.path("iss").asText());
        var audience = claims.path("aud");
        assertEquals(AUDIENCE, audience.isArray() ? audience.get(0).asText() : audience.asText());
        assertEquals(CLOCK.instant().getEpochSecond(), claims.path("iat").asLong());
        assertEquals(1800, issued.expiresIn());
        assertEquals(claims.path("iat").asLong() + issued.expiresIn(), claims.path("exp").asLong());
        var names = new HashSet<String>();
        claims.fieldNames().forEachRemaining(names::add);
        assertTrue(Set.of("sub", "iss", "aud", "iat", "exp", "jti").containsAll(names));
    }

    @Test
    void rejectsShortKeysWithoutDisclosingSource() throws Exception {
        String location = writeKey(new byte[16]);
        var error = assertThrows(AuthenticationFailureException.class,
                () -> new SmallRyeAccessTokenIssuer(location, ISSUER, AUDIENCE, CLOCK));
        assertNull(error.getCause());
        assertFalse(error.toString().contains(location));
    }
}
