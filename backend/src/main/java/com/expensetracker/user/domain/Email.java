package com.expensetracker.user.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public record Email(String value) {
    private static final String ATOM = "[a-z0-9!#$%&'*+/=?^_`{|}~-]+";
    private static final String LABEL = "[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?";
    private static final Pattern ADDRESS = Pattern.compile(
            ATOM + "(?:\\." + ATOM + ")*@" + LABEL + "(?:\\." + LABEL + ")+");

    public Email {
        if (value == null) {
            throw new IllegalArgumentException("Email is required");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (value.length() > 254 || !ADDRESS.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid email address");
        }
    }

    @Override
    public String toString() {
        return "Email[redacted]";
    }
}
