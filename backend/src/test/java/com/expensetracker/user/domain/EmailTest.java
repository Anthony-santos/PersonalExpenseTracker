package com.expensetracker.user.domain;

import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class EmailTest {
    @Test
    @ResourceLock(Resources.LOCALE)
    void normalizesIndependentlyOfDefaultLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("iris.s+work@sub.example.org",
                    new Email("  IRIS.S+Work@Sub.Example.ORG\t").value());
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void equalityAndHashingUseTheNormalizedAddress() {
        Email email = new Email(" Demo@Example.com ");
        assertTrue(Set.of(email).contains(new Email("demo@example.COM")));
        assertNotEquals(email, new Email("demo+tag@example.com"));
        assertNotEquals(email, new Email("demo@example.org"));
    }

    @Test
    void checksLengthAfterNormalization() {
        String address = "a".repeat(64) + "@" + ("b".repeat(61) + ".").repeat(3) + "org";
        assertEquals(254, address.length());
        assertEquals(address, new Email(" " + address + " ").value());
        assertThrows(IllegalArgumentException.class, () -> new Email(address + "x"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "abc", "@example.org", "a@", "a@@example.org", "a@localhost",
            "a..b@example.org", ".a@example.org", "a.@example.org", "a b@example.org",
            "a@ex ample.org", "a@example..org", "a@-example.org", "a@example-.org",
            "a@exam_ple.org", "a@example.org.", "a@exam\nple.org"})
    void rejectsInvalidAddresses(String input) {
        assertThrows(IllegalArgumentException.class, () -> new Email(input));
    }

    @Test
    void diagnosticsDoNotRevealAddresses() {
        assertEquals("Email[redacted]", new Email("private@example.org").toString());
        var error = assertThrows(IllegalArgumentException.class, () -> new Email("private@"));
        assertFalse(error.getMessage().contains("private"));
    }
}
