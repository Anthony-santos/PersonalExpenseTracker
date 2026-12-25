package com.expensetracker.user.controller;

import com.expensetracker.shared.controller.StrictJsonReader;
import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.usecase.GetCurrentUserUseCase;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
import io.quarkus.resteasy.reactive.jackson.CustomDeserialization;
import io.quarkus.security.Authenticated;
import io.quarkus.security.UnauthorizedException;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.core.Context;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;

import java.time.Clock;
import java.util.UUID;

@Path("/api/v1")
public class UserController {
    private final RegisterUserUseCase registration;
    private final GetCurrentUserUseCase currentUser;
    private final JsonWebToken token;
    private final Clock clock;

    public UserController(RegisterUserUseCase registration, GetCurrentUserUseCase currentUser,
                          JsonWebToken token, Clock clock) {
        this.registration = registration;
        this.currentUser = currentUser;
        this.token = token;
        this.clock = clock;
    }

    @GET
    @Path("/users/me")
    @Authenticated
    @Produces(MediaType.APPLICATION_JSON)
    @APIResponseSchema(value = UserResponse.class, responseCode = "200", responseDescription = "Current user")
    public Response profile() {
        var result = currentUser.execute(authenticatedId());
        var response = new UserResponse(result.id(), result.name(), result.email(), result.createdAt());
        return Response.ok(response).header(HttpHeaders.CACHE_CONTROL, "no-store").build();
    }

    private UUID authenticatedId() {
        // SmallRye JWT 4.6.4 retains its default grace when configured with zero skew.
        long now = clock.instant().getEpochSecond();
        Object expiration = token.getClaim("exp");
        Object notBefore = token.getClaim("nbf");
        if (!(expiration instanceof Number exp) || exp.longValue() <= now
                || (notBefore != null && (!(notBefore instanceof Number nbf) || nbf.longValue() > now))) {
            throw new UnauthorizedException();
        }
        Object subject = token.getClaim("sub");
        if (!(subject instanceof String value) || value.length() != 36) {
            throw new UnauthorizedException();
        }
        try {
            UUID id = UUID.fromString(value);
            if (!id.toString().equalsIgnoreCase(value)) {
                throw new UnauthorizedException();
            }
            return id;
        } catch (IllegalArgumentException invalid) {
            throw new UnauthorizedException();
        }
    }

    @POST
    @Path("/auth/register")
    @APIResponseSchema(value = UserResponse.class, responseCode = "201", responseDescription = "User registered")
    @PermitAll
    @CustomDeserialization(StrictJsonReader.class)
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response register(@NotNull @Valid RegisterUserRequest request, @Context UriInfo uri) {
        var result = registration.execute(new RegisterUserCommand(
                request.name(), request.email(), request.password()));
        var response = new UserResponse(result.id(), result.name(), result.email(), result.createdAt());
        return Response.created(uri.getBaseUri().resolve("/api/v1/users/me")).entity(response).build();
    }
}
