package com.expensetracker.user.controller;

import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.StrictJsonReader;
import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.usecase.GetCurrentUserUseCase;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
import io.quarkus.resteasy.reactive.jackson.CustomDeserialization;
import io.quarkus.security.Authenticated;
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
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;

@Path("/api/v1")
public class UserController {
    private final RegisterUserUseCase registration;
    private final GetCurrentUserUseCase currentUser;
    private final AuthenticatedUser actor;

    public UserController(RegisterUserUseCase registration, GetCurrentUserUseCase currentUser,
                          AuthenticatedUser actor) {
        this.registration = registration;
        this.currentUser = currentUser;
        this.actor = actor;
    }

    @GET
    @Path("/users/me")
    @Authenticated
    @Produces(MediaType.APPLICATION_JSON)
    @APIResponseSchema(value = UserResponse.class, responseCode = "200", responseDescription = "Current user")
    public Response profile() {
        var result = currentUser.execute(actor.id());
        var response = new UserResponse(result.id(), result.name(), result.email(), result.createdAt());
        return Response.ok(response).header(HttpHeaders.CACHE_CONTROL, "no-store").build();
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
