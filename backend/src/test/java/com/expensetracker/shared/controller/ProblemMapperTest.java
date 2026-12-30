package com.expensetracker.shared.controller;

import com.expensetracker.family.application.exception.FamilyException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProblemMapperTest {
    private final ProblemMapper mapper = new ProblemMapper();
    private final UriInfo uri = mock(UriInfo.class);

    @ParameterizedTest
    @CsvSource({"NOT_FOUND,404", "INSUFFICIENT_PERMISSION,403", "ARCHIVED,409", "CONFLICT,409",
            "PERSISTENCE_FAILURE,500"})
    void mapsFamilyFailuresWithoutInternalDiagnostics(FamilyException.Reason reason, int status) {
        when(uri.getRequestUri()).thenReturn(URI.create("https://example.org/api/v1/families?secret=value"));
        var response = mapper.family(new FamilyException(reason), uri);
        assertEquals(status, response.getStatus());
        assertEquals("application/problem+json", response.getMediaType().toString());
        var problem = assertInstanceOf(ProblemMapper.Problem.class, response.getEntity());
        assertEquals(status, problem.status());
        assertEquals("/api/v1/families", problem.instance());
        assertFalse(problem.detail().contains(reason.name()));
    }

    @Test
    void replacesUnsafeErrorBodiesAndOmitsQueryParameters() {
        when(uri.getRequestUri()).thenReturn(URI.create("https://example.org/api/v1/auth/register?private=value"));
        for (int status : new int[]{400, 500}) {
            var failure = new WebApplicationException(Response.status(status).entity("sensitive").build());
            var response = mapper.httpError(failure, uri);
            assertEquals(status, response.getStatus());
            assertEquals("application/problem+json", response.getMediaType().toString());
            var problem = assertInstanceOf(ProblemMapper.Problem.class, response.getEntity());
            assertEquals(status, problem.status());
            assertEquals("/api/v1/auth/register", problem.instance());
            assertFalse(problem.detail().contains("sensitive"));
        }
    }

    @Test
    void loginFailuresUseGenericProblemsWithoutQueryParameters() {
        when(uri.getRequestUri()).thenReturn(URI.create("https://example.org/api/v1/auth/login?private=value"));
        var denied = mapper.invalidCredentials(uri);
        assertEquals(401, denied.getStatus());
        assertEquals("application/problem+json", denied.getMediaType().toString());
        assertEquals(new ProblemMapper.Problem("about:blank", "Unauthorized", 401,
                "Invalid email or password.", "/api/v1/auth/login"), denied.getEntity());

        var unexpected = mapper.unexpected(uri);
        assertEquals(500, unexpected.getStatus());
        assertEquals(new ProblemMapper.Problem("about:blank", "Internal Server Error", 500,
                "An unexpected error occurred.", "/api/v1/auth/login"), unexpected.getEntity());
    }

    @Test
    void profileErrorsUseGenericProblemsAndChallengeOnlyUnauthenticatedRequests() {
        String path = "/api/v1/users/me";
        when(uri.getRequestUri()).thenReturn(URI.create("https://example.org" + path + "?private=value"));
        var denied = mapper.unauthorized(uri);
        assertEquals(401, denied.getStatus());
        assertEquals("Bearer", denied.getHeaderString("WWW-Authenticate"));
        assertEquals("application/problem+json", denied.getMediaType().toString());
        assertEquals(new ProblemMapper.Problem("about:blank", "Unauthorized", 401,
                "Authentication required.", path), denied.getEntity());
        var missing = mapper.userNotFound(uri);
        assertEquals(404, missing.getStatus());
        assertNull(missing.getHeaderString("WWW-Authenticate"));
        assertEquals(new ProblemMapper.Problem("about:blank", "Not Found", 404,
                "User not found.", path), missing.getEntity());
    }

    @Test
    void duplicateResponseHasNoDatabaseDetails() {
        when(uri.getRequestUri()).thenReturn(URI.create("https://example.org/api/v1/auth/register"));
        var response = mapper.duplicate(uri);
        assertEquals(409, response.getStatus());
        var problem = assertInstanceOf(ProblemMapper.Problem.class, response.getEntity());
        assertEquals("Email is already registered.", problem.detail());
    }
}
