package com.expensetracker.shared.controller;

import com.expensetracker.auth.application.exception.InvalidCredentialsException;
import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.report.application.exception.ReportNotFoundException;
import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.transaction.application.exception.TransactionException;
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

    @ServerExceptionMapper
    public Response family(FamilyException failure, UriInfo uri) {
        return switch (failure.reason()) {
            case NOT_FOUND -> problem(Response.Status.NOT_FOUND, "Resource not found.", uri);
            case INSUFFICIENT_PERMISSION -> problem(Response.Status.FORBIDDEN, "Insufficient permission.", uri);
            case ARCHIVED -> problem(Response.Status.CONFLICT, "Family is archived.", uri);
            case CONFLICT -> problem(Response.Status.CONFLICT, "Operation conflicts with the current state.", uri);
            case PERSISTENCE_FAILURE -> unexpected(uri);
        };
    }

    @ServerExceptionMapper
    public Response category(CategoryException failure, UriInfo uri) {
        return switch (failure.reason()) {
            case NOT_FOUND -> problem(Response.Status.NOT_FOUND, "Resource not found.", uri);
            case INSUFFICIENT_PERMISSION -> problem(Response.Status.FORBIDDEN, "Insufficient permission.", uri);
            case ARCHIVED -> problem(Response.Status.CONFLICT, "Family is archived.", uri);
            case DUPLICATE_NAME -> problem(Response.Status.CONFLICT, "Category name already exists.", uri);
            case IN_USE -> problem(Response.Status.CONFLICT, "Category is in use.", uri);
            case CONFLICT -> problem(Response.Status.CONFLICT, "Operation conflicts with the current state.", uri);
            case PERSISTENCE_FAILURE -> unexpected(uri);
        };
    }

    @ServerExceptionMapper
    public Response transaction(TransactionException failure, UriInfo uri) {
        return switch (failure.reason()) {
            case NOT_FOUND -> problem(Response.Status.NOT_FOUND, "Resource not found.", uri);
            case INSUFFICIENT_PERMISSION -> problem(Response.Status.FORBIDDEN, "Insufficient permission.", uri);
            case ARCHIVED -> problem(Response.Status.CONFLICT, "Family is archived.", uri);
            case CONFLICT -> problem(Response.Status.CONFLICT, "Operation conflicts with the current state.", uri);
            case PERSISTENCE_FAILURE -> unexpected(uri);
        };
    }

    @ServerExceptionMapper
    public Response savingPot(SavingPotException failure, UriInfo uri) {
        return switch (failure.reason()) {
            case NOT_FOUND -> problem(Response.Status.NOT_FOUND, "Resource not found.", uri);
            case INSUFFICIENT_PERMISSION -> problem(Response.Status.FORBIDDEN, "Insufficient permission.", uri);
            case ARCHIVED -> problem(Response.Status.CONFLICT, "Family or saving pot is archived.", uri);
            case DUPLICATE_NAME -> problem(Response.Status.CONFLICT, "Saving pot name already exists.", uri);
            case STALE_VERSION -> problem(Response.Status.CONFLICT, "Refresh the saving pot and retry.", uri);
            case CONFLICT -> problem(Response.Status.CONFLICT, "Operation conflicts with the current state.", uri);
            case PERSISTENCE_FAILURE -> unexpected(uri);
        };
    }

    @ServerExceptionMapper(ReportNotFoundException.class)
    public Response reportNotFound(UriInfo uri) {
        return problem(Response.Status.NOT_FOUND, "Resource not found.", uri);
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
