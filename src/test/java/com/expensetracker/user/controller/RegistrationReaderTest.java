package com.expensetracker.user.controller;

import com.expensetracker.shared.controller.StrictJsonReader;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationReaderTest {
    private final ObjectReader reader = new StrictJsonReader()
            .apply(new ObjectMapper(), RegisterUserRequest.class);

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"password\":123456789012}",
            "{\"password\":1.2}",
            "{\"name\":true}",
            "{\"email\":42}",
            "{\"password\":\"first\",\"password\":\"second\"}",
            "{\"userId\":\"untrusted\"}",
            "{} {}"
    })
    void rejectsNonStringFieldsAndAmbiguousDocuments(String json) {
        assertThrows(JsonProcessingException.class, () -> reader.readValue(json));
    }

    @Test
    void acceptsNumericLookingPasswordsOnlyAsExactStrings() throws Exception {
        RegisterUserRequest request = reader.readValue("""
                {"name":"Ada","email":"ada@example.org","password":" 001234567890 "}
                """);
        assertEquals(" 001234567890 ", request.password());
    }
}
