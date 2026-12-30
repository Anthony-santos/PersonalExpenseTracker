package com.expensetracker.auth.controller;

import com.expensetracker.auth.application.model.LoginCommand;
import com.expensetracker.auth.application.usecase.LoginUseCase;
import com.expensetracker.shared.controller.StrictJsonReader;
import io.quarkus.resteasy.reactive.jackson.CustomDeserialization;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;

@Path("/api/v1/auth/login")
public class LoginController {
    private final LoginUseCase login;

    public LoginController(LoginUseCase login) {
        this.login = login;
    }

    @POST
    @APIResponseSchema(value = LoginResponse.class, responseCode = "200", responseDescription = "Access token issued")
    @PermitAll
    @CustomDeserialization(StrictJsonReader.class)
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response login(@NotNull @Valid LoginRequest request) {
        var result = login.execute(new LoginCommand(request.email(), request.password()));
        var response = new LoginResponse(result.accessToken(), result.tokenType(), result.expiresIn());
        return Response.ok(response).header(HttpHeaders.CACHE_CONTROL, "no-store").build();
    }
}
