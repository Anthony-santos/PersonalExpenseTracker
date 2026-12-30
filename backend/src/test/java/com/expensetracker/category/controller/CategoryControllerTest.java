package com.expensetracker.category.controller;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.category.application.usecase.*;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.ProblemMapper;
import com.expensetracker.shared.controller.StrictJsonReader;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.expensetracker.shared.domain.TransactionType.EXPENSE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CategoryControllerTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Instant now = Instant.now();
    private final AuthenticatedUser user = mock(AuthenticatedUser.class);
    private final CreateCategoryUseCase create = mock(CreateCategoryUseCase.class);
    private final ListCategoriesUseCase list = mock(ListCategoriesUseCase.class);
    private final GetFamilyCategoryUseCase get = mock(GetFamilyCategoryUseCase.class);
    private final DeleteFamilyCategoryUseCase delete = mock(DeleteFamilyCategoryUseCase.class);
    private final CategoryController personal = new CategoryController(user, create, list,
            mock(GetCategoryUseCase.class), mock(UpdateCategoryUseCase.class), mock(DeleteCategoryUseCase.class));
    private final FamilyCategoryController nested = new FamilyCategoryController(user,
            mock(CreateFamilyCategoryUseCase.class), mock(ListFamilyCategoriesUseCase.class), get,
            mock(UpdateFamilyCategoryUseCase.class), delete);

    CategoryControllerTest() {
        when(user.id()).thenReturn(actor);
    }

    @Test
    void createdResponsePointsToPrivateCategory() {
        var uri = mock(UriInfo.class);
        when(uri.getAbsolutePathBuilder()).thenReturn(UriBuilder.fromPath("/api/v1/categories"));
        when(create.execute(actor, "Food", EXPENSE)).thenReturn(new CategoryResult(id, "Food", EXPENSE, now));
        var response = personal.create(new CategoryRequest("Food", "EXPENSE"), uri);
        assertEquals(201, response.getStatus());
        assertEquals(URI.create("/api/v1/categories/" + id), response.getLocation());
        assertEquals(new CategoryResponse(id, "Food", EXPENSE, now), response.getEntity());
    }

    @Test
    void optionalFilterUsesAuthenticatedActor() {
        personal.list(List.of());
        personal.list(List.of("EXPENSE"));
        verify(list).execute(actor, null);
        verify(list).execute(actor, EXPENSE);
        assertThrows(IllegalArgumentException.class, () -> personal.list(List.of("INCOME", "EXPENSE")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "expense", "OTHER", " INCOME"})
    void rejectsInvalidTypes(String type) {
        assertThrows(IllegalArgumentException.class, () -> personal.list(List.of(type)));
        assertThrows(IllegalArgumentException.class, () -> new CategoryRequest("Food", type).transactionType());
        verifyNoInteractions(list);
    }

    @Test
    void nestedRoutesUseBothIdsAndPreserveOriginalCreator() {
        var author = UUID.randomUUID();
        when(get.execute(actor, family, id)).thenReturn(new FamilyCategoryResult(id, family, "Food", EXPENSE, author, now));
        assertEquals(new FamilyCategoryResponse(id, "Food", EXPENSE, now, family, author),
                nested.get(family.toString(), id.toString()));
        nested.delete(family.toString(), id.toString());
        verify(delete).execute(actor, family, id);
    }

    @Test
    void malformedPathsNeverReachUseCases() {
        assertThrows(IllegalArgumentException.class, () -> nested.get("1-1-1-1-1", id.toString()));
        assertThrows(IllegalArgumentException.class, () -> nested.delete(family.toString(), "bad"));
        verifyNoInteractions(get, delete);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":1,\"type\":\"INCOME\"}",
            "{\"name\":\"A\",\"type\":0}",
            "{\"name\":\"A\",\"type\":\"INCOME\",\"userId\":\"override\"}",
            "{\"name\":\"A\",\"name\":\"B\",\"type\":\"INCOME\"}"
    })
    void rejectsCoercionAndUnexpectedProperties(String json) {
        var reader = new StrictJsonReader().apply(new ObjectMapper(), CategoryRequest.class);
        assertThrows(JsonProcessingException.class, () -> reader.readValue(json));
    }

    @ParameterizedTest
    @CsvSource({"NOT_FOUND,404", "INSUFFICIENT_PERMISSION,403", "ARCHIVED,409", "IN_USE,409",
            "DUPLICATE_NAME,409", "CONFLICT,409", "PERSISTENCE_FAILURE,500"})
    void mapsProblems(CategoryException.Reason reason, int status) {
        var uri = mock(UriInfo.class);
        when(uri.getRequestUri()).thenReturn(URI.create("/api/v1/categories?type=EXPENSE"));
        var response = new ProblemMapper().category(new CategoryException(reason), uri);
        assertEquals(status, response.getStatus());
        assertEquals("application/problem+json", response.getMediaType().toString());
        var problem = assertInstanceOf(ProblemMapper.Problem.class, response.getEntity());
        assertEquals(status, problem.status());
        assertEquals("/api/v1/categories", problem.instance());
        assertFalse(problem.detail().contains(reason.name()));
    }
}
