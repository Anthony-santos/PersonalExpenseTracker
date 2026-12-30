package com.expensetracker.auth.security;

import io.quarkus.elytron.security.common.BcryptUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BCryptPasswordHasherTest {
    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher();

    @Test
    void saltsIndependentlyAndVerifiesTheFullUtf8Password() {
        String password = "é".repeat(36);
        String hash = hasher.hash(password);
        assertNotEquals(hash, hasher.hash(password));
        assertTrue(BcryptUtil.matches(password, hash));
        assertFalse(BcryptUtil.matches("é".repeat(35) + "a", hash));
    }

    @Test
    void rejectsRatherThanTruncating() {
        String password = "é".repeat(36) + "x";
        var error = assertThrows(IllegalArgumentException.class, () -> hasher.hash(password));
        assertFalse(error.toString().contains(password));
    }
}
