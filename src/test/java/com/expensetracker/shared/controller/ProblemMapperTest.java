package com.expensetracker.shared.controller;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProblemMapperTest {
    private final ProblemMapper mapper = new ProblemMapper();
    private final UriInfo uri = mock(UriInfo.class);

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
    void duplicateResponseHasNoDatabaseDetails() {
        when(uri.getRequestUri()).thenReturn(URI.create("https://example.org/api/v1/auth/register"));
        var response = mapper.duplicate(uri);
        assertEquals(409, response.getStatus());
        var problem = assertInstanceOf(ProblemMapper.Problem.class, response.getEntity());
        assertEquals("Email is already registered.", problem.detail());
    }
}
