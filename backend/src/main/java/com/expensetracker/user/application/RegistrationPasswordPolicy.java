package com.expensetracker.user.application;

import java.nio.charset.StandardCharsets;

public final class RegistrationPasswordPolicy {
    private RegistrationPasswordPolicy() {
    }

    public static void validate(String password) {
        if (password == null || password.isBlank() || password.codePointCount(0, password.length()) < 12) {
            throw new IllegalArgumentException("Password must contain at least 12 characters and not be blank");
        }
        if (password.length() > 72 || !StandardCharsets.UTF_8.newEncoder().canEncode(password)
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must be valid UTF-8 and at most 72 bytes");
        }
    }
}
