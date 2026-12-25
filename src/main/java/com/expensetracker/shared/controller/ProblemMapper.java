package com.expensetracker.shared.controller;

import com.expensetracker.auth.application.exception.InvalidCredentialsException;
import com.expensetracker.user.application.exception.DuplicateEmailException;
import com.expensetracker.user.application.exception.UserNotFoundException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import io.quarkus.hibernate.validator.runtime.jaxrs.ResteasyReactiveViolationException;
import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.UnauthorizedException;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.UriInfo;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class ProblemMapper {
    public record Problem(String type, String title, int status, String detail, String instance) {}

    @ServerExceptionMapper({IllegalArgumentException.class, BadRequestException.class,
            ResteasyReactiveViolationException.class, JsonProcessingException.class, MismatchedInputException.class})
    public Response invalid(UriInfo uri) {
        return problem(Response.Status.BAD_REQUEST, "Invalid request data.", uri);
    }

    @ServerExceptionMapper(InvalidCredentialsException.class)
    public Response invalidCredentials(UriInfo uri) {
        return problem(Response.Status.UNAUTHORIZED, "Invalid email or password.", uri);
    }

    @ServerExceptionMapper({UnauthorizedException.class, AuthenticationFailedException.class})
    public Response unauthorized(UriInfo uri) {
        return Response.fromResponse(problem(Response.Status.UNAUTHORIZED, "Authentication required.", uri))
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer").build();
    }

    @ServerExceptionMapper(UserNotFoundException.class)
    public Response userNotFound(UriInfo uri) {
        return problem(Response.Status.NOT_FOUND, "User not found.", uri);
    }

    @ServerExceptionMapper(DuplicateEmailException.class)
    public Response duplicate(UriInfo uri) {
        return problem(Response.Status.CONFLICT, "Email is already registered.", uri);
    }

    @ServerExceptionMapper
    public Response httpError(WebApplicationException failure, UriInfo uri) {
        int status = failure.getResponse().getStatus();
        if (status == 400) {
            return invalid(uri);
        }
        return status < 500 ? failure.getResponse() : unexpected(uri);
    }

    @ServerExceptionMapper(Exception.class)
    public Response unexpected(UriInfo uri) {
        return problem(Response.Status.INTERNAL_SERVER_ERROR, "An unexpected error occurred.", uri);
    }

    private Response problem(Response.Status status, String detail, UriInfo uri) {
        var body = new Problem("about:blank", status.getReasonPhrase(), status.getStatusCode(),
                detail, uri.getRequestUri().getRawPath());
        return Response.status(status).type("application/problem+json").entity(body).build();
    }
}
