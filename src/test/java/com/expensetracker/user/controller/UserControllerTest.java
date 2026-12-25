package com.expensetracker.user.controller;

import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.model.RegisterUserResult;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserControllerTest {
    @Test
    void sendsCredentialsOnlyToTheUseCaseAndReturnsPublicData() throws Exception {
        var uri = mock(UriInfo.class);
        when(uri.getBaseUri()).thenReturn(URI.create("https://example.org/"));
        var registration = mock(RegisterUserUseCase.class);
        var request = new RegisterUserRequest(" Ada ", "ADA@example.org", "synthetic-test");
        var result = new RegisterUserResult(UUID.randomUUID(), "Ada", "ada@example.org", Instant.EPOCH);
        when(registration.execute(new RegisterUserCommand(request.name(), request.email(), request.password())))
                .thenReturn(result);

        var response = new UserController(registration).register(request, uri);
        assertEquals(201, response.getStatus());
        assertEquals(URI.create("https://example.org/api/v1/users/me"), response.getLocation());
        assertEquals(new UserResponse(result.id(), result.name(), result.email(), result.createdAt()),
                response.getEntity());
        assertFalse(request.toString().contains(request.password()));
        assertFalse(new ObjectMapper().writeValueAsString(request).contains(request.password()));
    }
}
