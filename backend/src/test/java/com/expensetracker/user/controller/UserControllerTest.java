package com.expensetracker.user.controller;

import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.user.application.model.GetCurrentUserResult;
import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.usecase.GetCurrentUserUseCase;
import com.expensetracker.user.application.model.RegisterUserResult;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.security.UnauthorizedException;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserControllerTest {
    private final Clock clock = Clock.fixed(Instant.ofEpochSecond(1000), ZoneOffset.UTC);
    private final JsonWebToken token = mock(JsonWebToken.class);
    private final GetCurrentUserUseCase profiles = mock(GetCurrentUserUseCase.class);
    private final RegisterUserUseCase registration = mock(RegisterUserUseCase.class);
    private final UserController controller = new UserController(registration, profiles, new AuthenticatedUser(token, clock));

    @Test
    void delegatesOnlyVerifiedSubjectAndReturnsNonCacheableProfile() {
        var id = UUID.randomUUID();
        when(token.getClaim("sub")).thenReturn(id.toString());
        when(token.getClaim("nbf")).thenReturn(1000L);
        when(token.getClaim("exp")).thenReturn(1001L);
        when(profiles.execute(id)).thenReturn(new GetCurrentUserResult(id, "Ada", "ada@example.org", Instant.EPOCH));
        var response = controller.profile();
        assertEquals(200, response.getStatus());
        assertEquals("no-store", response.getHeaderString("Cache-Control"));
        assertEquals(new UserResponse(id, "Ada", "ada@example.org", Instant.EPOCH), response.getEntity());
        assertEquals(4, UserResponse.class.getRecordComponents().length);
        assertEquals("UserResponse[id=" + id + "]", response.getEntity().toString());
        verify(profiles).execute(id);
        verifyNoInteractions(registration);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"invalid", "1-1-1-1-1", "zzzzzzzz-zzzz-zzzz-zzzz-zzzzzzzzzzzz"})
    void rejectsInvalidSubject(String subject) {
        when(token.getClaim("exp")).thenReturn(1001L);
        when(token.getClaim("sub")).thenReturn(subject);
        assertThrows(UnauthorizedException.class, controller::profile);
        verifyNoInteractions(profiles);
    }

    @Test
    void rejectsNonStringSubject() {
        when(token.getClaim("exp")).thenReturn(1001L);
        when(token.getClaim("sub")).thenReturn(123);
        assertThrows(UnauthorizedException.class, controller::profile);
        verifyNoInteractions(profiles);
    }

    @ParameterizedTest
    @ValueSource(longs = {999, 1000})
    void rejectsAtAndAfterExpiration(long expiration) {
        when(token.getClaim("exp")).thenReturn(expiration);
        when(token.getClaim("sub")).thenReturn(UUID.randomUUID().toString());
        assertThrows(UnauthorizedException.class, controller::profile);
        verifyNoInteractions(profiles);
    }

    @Test
    void rejectsMissingExpirationBeforeLookup() {
        when(token.getClaim("sub")).thenReturn(UUID.randomUUID().toString());
        assertThrows(UnauthorizedException.class, controller::profile);
        verifyNoInteractions(profiles);
    }

    @Test
    void rejectsFutureNotBefore() {
        when(token.getClaim("exp")).thenReturn(1100L);
        when(token.getClaim("nbf")).thenReturn(1001L);
        when(token.getClaim("sub")).thenReturn(UUID.randomUUID().toString());
        assertThrows(UnauthorizedException.class, controller::profile);
        verifyNoInteractions(profiles);
    }

    @Test
    void sendsCredentialsOnlyToTheUseCaseAndReturnsPublicData() throws Exception {
        var uri = mock(UriInfo.class);
        when(uri.getBaseUri()).thenReturn(URI.create("https://example.org/"));
        var request = new RegisterUserRequest(" Ada ", "ADA@example.org", "synthetic-test");
        var result = new RegisterUserResult(UUID.randomUUID(), "Ada", "ada@example.org", Instant.EPOCH);
        when(registration.execute(new RegisterUserCommand(request.name(), request.email(), request.password())))
                .thenReturn(result);

        var response = controller.register(request, uri);
        assertEquals(201, response.getStatus());
        assertEquals(URI.create("https://example.org/api/v1/users/me"), response.getLocation());
        assertEquals(new UserResponse(result.id(), result.name(), result.email(), result.createdAt()),
                response.getEntity());
        assertFalse(request.toString().contains(request.password()));
        assertFalse(new ObjectMapper().writeValueAsString(request).contains(request.password()));
    }
}
