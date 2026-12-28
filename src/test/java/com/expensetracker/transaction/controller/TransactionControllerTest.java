package com.expensetracker.transaction.controller;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.ProblemMapper;
import com.expensetracker.shared.controller.StrictJsonReader;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.model.*;
import com.expensetracker.transaction.application.usecase.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.expensetracker.shared.domain.TransactionType.EXPENSE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionControllerTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final UUID category = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2028, 2, 29);
    private final Instant now = Instant.EPOCH;
    private final BigDecimal amount = new BigDecimal("99999999999999999.99");
    private final AuthenticatedUser user = mock(AuthenticatedUser.class);
    private final CreateTransactionUseCase create = mock(CreateTransactionUseCase.class);
    private final ListTransactionsUseCase list = mock(ListTransactionsUseCase.class);
    private final TransactionController personal = new TransactionController(user, create, list,
            mock(GetTransactionUseCase.class), mock(UpdateTransactionUseCase.class), mock(DeleteTransactionUseCase.class));
    private final ListFamilyTransactionsUseCase familyList = mock(ListFamilyTransactionsUseCase.class);
    private final DeleteFamilyTransactionUseCase delete = mock(DeleteFamilyTransactionUseCase.class);
    private final FamilyTransactionController nested = new FamilyTransactionController(user,
            mock(CreateFamilyTransactionUseCase.class), familyList, mock(GetFamilyTransactionUseCase.class),
            mock(UpdateFamilyTransactionUseCase.class), delete);

    TransactionControllerTest() {
        when(user.id()).thenReturn(actor);
    }

    @Test
    void createsFromExactJsonNumberAndBuildsLocation() throws Exception {
        var reader = new StrictJsonReader().apply(new ObjectMapper(), TransactionRequest.class);
        TransactionRequest request = reader.readValue("""
                {"description":"Trip","amount":99999999999999999.99,"type":"EXPENSE",
                 "date":"2028-02-29","categoryId":"%s"}
                """.formatted(category));
        var uri = mock(UriInfo.class);
        when(uri.getAbsolutePathBuilder()).thenReturn(UriBuilder.fromPath("/api/v1/transactions"));
        assertEquals(amount, request.command().amount().value());
        when(create.execute(actor, request.command())).thenReturn(
                new TransactionResult(id, "Trip", amount, EXPENSE, category, date, now, now));
        var response = personal.create(request, uri);
        assertEquals(201, response.getStatus());
        assertEquals(URI.create("/api/v1/transactions/" + id), response.getLocation());
        assertEquals(new TransactionResponse(id, "Trip", amount, EXPENSE, category, date, now, now), response.getEntity());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"amount\":\"12.50\"}", "{\"amount\":false}", "{\"description\":42}",
            "{\"amount\":1,\"amount\":2}", "{\"createdBy\":\"actor\"}", "{} {}"})
    void rejectsInvalidJsonShapes(String json) {
        var reader = new StrictJsonReader().apply(new ObjectMapper(), TransactionRequest.class);
        assertThrows(JsonProcessingException.class, () -> reader.readValue(json));
    }

    @ParameterizedTest
    @ValueSource(strings = {"createdBy", "userId", "familyGroupId", "scope", "role"})
    void rejectsIdentityOverridesOnOtherwiseValidTransactions(String field) {
        var reader = new StrictJsonReader().apply(new ObjectMapper(), TransactionRequest.class);
        var json = """
                {"description":"Trip","amount":10,"type":"EXPENSE","categoryId":"%s",
                 "date":"2028-02-29","%s":"%s"}
                """.formatted(category, field, actor);
        assertThrows(JsonProcessingException.class, () -> reader.readValue(json));
    }

    @Test
    void emptyPagePreservesDefaults() {
        var defaults = TransactionQuery.of(null, null, null, null, null, null);
        when(list.execute(actor, defaults)).thenReturn(new Page<>(List.of(), 0, 20, 0));
        assertEquals(new TransactionPage<>(List.of(), 0, 20, 0, 0), personal.list(new TransactionFilters()));
    }

    @Test
    void forwardsFamilyFiltersAndRetainsOriginalAuthorAndTotals() {
        var author = UUID.randomUUID();
        var filters = new TransactionFilters();
        filters.type = List.of("EXPENSE");
        filters.categoryId = List.of(category.toString());
        filters.startDate = filters.endDate = List.of(date.toString());
        filters.page = List.of("1");
        filters.size = List.of("2");
        filters.sort = List.of("amount,asc");
        var query = new TransactionQuery(EXPENSE, category, new DateRange(date, date), 1, 2, TransactionQuery.Sort.AMOUNT_ASC);
        var result = new FamilyTransactionResult(id, "Trip", amount, EXPENSE, category, date, now, now, family, author);
        when(familyList.execute(actor, family, query)).thenReturn(new Page<>(List.of(result), 1, 2, 3));
        var page = nested.list(family.toString(), filters);
        assertEquals(3, page.totalElements());
        assertEquals(2, page.totalPages());
        assertEquals(1, page.page());
        assertEquals(2, page.size());
        assertEquals(author, page.items().getFirst().createdBy());
        assertEquals(family, page.items().getFirst().familyGroupId());
    }

    @Test
    void deletesWithBothCanonicalIdsAndVerifiedActor() {
        nested.delete(family.toString(), id.toString());
        verify(delete).execute(actor, family, id);
        assertThrows(IllegalArgumentException.class, () -> nested.delete("1-1-1-1-1", id.toString()));
        assertThrows(IllegalArgumentException.class, () -> nested.delete(family.toString(), "bad"));
        verifyNoMoreInteractions(delete);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-02-29", "2026-01-01T00:00:00Z", "2026-1-1", "", "0000-01-01"})
    void rejectsInvalidBodyAndFilterDates(String value) {
        var filters = new TransactionFilters();
        filters.startDate = List.of(value);
        assertThrows(IllegalArgumentException.class, filters::query);
        var request = new TransactionRequest("Trip", amount, "EXPENSE", category.toString(), value);
        assertThrows(IllegalArgumentException.class, request::command);
    }

    @ParameterizedTest
    @CsvSource({"'date,asc',DATE_ASC", "'date,desc',DATE_DESC", "'amount,asc',AMOUNT_ASC", "'amount,desc',AMOUNT_DESC"})
    void supportsDocumentedSorts(String value, TransactionQuery.Sort expected) {
        var filters = new TransactionFilters();
        filters.sort = List.of(value);
        assertEquals(expected, filters.query().sort());
    }

    @Test
    void rejectsInvalidOrRepeatedFiltersBeforeLookup() {
        var filters = new TransactionFilters();
        filters.size = List.of("101");
        assertThrows(IllegalArgumentException.class, () -> personal.list(filters));
        filters.size = List.of("1", "2");
        assertThrows(IllegalArgumentException.class, () -> personal.list(filters));
        filters.size = null;
        filters.page = List.of("2147483648");
        assertThrows(IllegalArgumentException.class, () -> personal.list(filters));
        filters.page = null;
        filters.sort = List.of("name,asc");
        assertThrows(IllegalArgumentException.class, () -> personal.list(filters));
        verifyNoInteractions(list);
    }

    @ParameterizedTest
    @CsvSource({"NOT_FOUND,404", "INSUFFICIENT_PERMISSION,403", "ARCHIVED,409", "CONFLICT,409", "PERSISTENCE_FAILURE,500"})
    void mapsSanitizedProblems(TransactionException.Reason reason, int status) {
        var uri = mock(UriInfo.class);
        when(uri.getRequestUri()).thenReturn(URI.create("/api/v1/transactions?page=1"));
        var response = new ProblemMapper().transaction(new TransactionException(reason), uri);
        assertEquals(status, response.getStatus());
        assertEquals("application/problem+json", response.getMediaType().toString());
        var body = assertInstanceOf(ProblemMapper.Problem.class, response.getEntity());
        assertEquals(status, body.status());
        assertEquals("/api/v1/transactions", body.instance());
        assertFalse(body.detail().contains(reason.name()));
    }
}
