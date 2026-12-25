package com.expensetracker.auth.controller;

import com.expensetracker.auth.application.exception.AuthenticationFailureException;
import com.expensetracker.auth.application.exception.InvalidCredentialsException;
import com.expensetracker.auth.application.model.LoginCommand;
import com.expensetracker.auth.application.model.LoginResult;
import com.expensetracker.auth.application.usecase.LoginUseCase;
import com.expensetracker.shared.controller.StrictJsonReader;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.HttpHeaders;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginControllerTest {
    private final LoginUseCase login = mock(LoginUseCase.class);
    private final LoginController controller = new LoginController(login);
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void delegatesExactInputAndReturnsOnlyNonCacheableTokenResponse() throws Exception {
        var request = new LoginRequest(" Ada@Example.org ", " synthetic password ");
        var command = new LoginCommand(request.email(), request.password());
        when(login.execute(command)).thenReturn(new LoginResult("synthetic", "Bearer", 1800));

        var response = controller.login(request);
        verify(login).execute(command);
        assertEquals(200, response.getStatus());
        assertEquals("no-store", response.getHeaderString(HttpHeaders.CACHE_CONTROL));
        var body = assertInstanceOf(LoginResponse.class, response.getEntity());
        assertEquals(new LoginResponse("synthetic", "Bearer", 1800), body);
        assertEquals(3, mapper.valueToTree(body).size());
        assertFalse(mapper.valueToTree(request).has("password"));
        assertEquals("LoginRequest[redacted]", request.toString());
        assertEquals("LoginResponse[redacted]", body.toString());
    }

    @Test
    void propagatesCredentialAndOperationalFailuresToTheMapper() {
        when(login.execute(any())).thenThrow(new InvalidCredentialsException())
                .thenThrow(new AuthenticationFailureException());
        var request = new LoginRequest("ada@example.org", "synthetic");
        assertThrows(InvalidCredentialsException.class, () -> controller.login(request));
        assertThrows(AuthenticationFailureException.class, () -> controller.login(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"email\":1}", "{\"password\":true}", "{\"password\":1.5}",
            "{\"password\":\"first\",\"password\":\"second\"}", "{\"name\":\"extra\"}", "{} {}", "{"})
    void rejectsInvalidJson(String json) {
        var reader = new StrictJsonReader().apply(mapper, LoginRequest.class);
        assertThrows(JsonProcessingException.class, () -> reader.readValue(json));
    }
}
