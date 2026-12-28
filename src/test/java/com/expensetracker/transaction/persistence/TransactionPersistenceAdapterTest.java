package com.expensetracker.transaction.persistence;

import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.domain.Transaction;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.*;
import static com.expensetracker.shared.domain.TransactionType.EXPENSE;
import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionPersistenceAdapterTest {
    private final TransactionPanacheRepository rows = mock(TransactionPanacheRepository.class);
    private final TransactionPersistenceAdapter adapter = new TransactionPersistenceAdapter(rows);
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final UUID category = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 12, 28);
    private final Money amount = new Money(new BigDecimal("99999999999999999.99"));
    private final Transaction personal = Transaction.personal(id, actor,
            new Transaction.CategoryReference(category, PERSONAL, actor, EXPENSE),
            "Trip", amount, EXPENSE, date, Instant.EPOCH);
    private final Transaction shared = Transaction.family(id, family, actor,
            new Transaction.CategoryReference(category, FAMILY, family, EXPENSE),
            "Fare", amount, EXPENSE, date, Instant.EPOCH);

    @Test
    void roundTripsBothScopesAndDistinctAuditTimes() {
        for (var entry : List.of(personal, shared)) {
            var edited = entry.update(entry.category(), "Edited", amount, EXPENSE, date, Instant.ofEpochSecond(10));
            var row = TransactionMapper.toEntity(edited);
            assertEquals(amount.value(), row.amount);
            assertEquals(edited, TransactionMapper.toDomain(row));
        }
    }

    @Test
    void rejectsCorruptOwnership() {
        var row = TransactionMapper.toEntity(shared);
        row.userId = actor;
        assertThrows(IllegalArgumentException.class, () -> TransactionMapper.toDomain(row));
    }

    @Test
    void mismatchedOwnersCannotWrite() {
        assertThrows(TransactionException.class, () -> adapter.insertPersonal(actor, shared));
        assertThrows(TransactionException.class, () -> adapter.updateFamily(actor, shared));
        assertThrows(TransactionException.class, () -> adapter.insertFamily(family, personal));
        assertThrows(TransactionException.class, () -> adapter.updatePersonal(family, personal));
        verifyNoInteractions(rows);
    }

    @Test
    void usageChecksIncludeOwnerScopeAndCategory() {
        var personalParams = Map.<String, Object>of("owner", actor, "category", category);
        var familyParams = Map.<String, Object>of("owner", family, "category", category);
        when(rows.count("scope = PERSONAL and userId = :owner and categoryId = :category", personalParams)).thenReturn(1L);
        when(rows.count("scope = FAMILY and familyGroupId = :owner and categoryId = :category", familyParams)).thenReturn(2L);
        assertTrue(adapter.isPersonalReferenced(actor, category));
        assertTrue(adapter.isFamilyReferenced(family, category));
        assertFalse(adapter.isFamilyReferenced(actor, category));
    }

    @Test
    void mutationsScopeByOwnerAndRejectMissingRows() {
        assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> adapter.deletePersonal(actor, id)).reason());
        verify(rows).delete("scope = PERSONAL and userId = :owner and id = :id", Map.of("owner", actor, "id", id));
        assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> adapter.updateFamily(family, shared)).reason());
        verify(rows).update(contains("scope = FAMILY and familyGroupId = :owner and id = :id and createdBy = :author"),
                eq(Map.of("owner", family, "id", id, "author", actor, "type", EXPENSE, "entryDate", date,
                        "category", category, "description", "Fare", "amount", amount.value(), "updatedAt", Instant.EPOCH)));
    }

    @ParameterizedTest
    @CsvSource({"DATE_DESC,entryDate desc", "DATE_ASC,entryDate asc", "AMOUNT_DESC,amount desc", "AMOUNT_ASC,amount asc"})
    @SuppressWarnings("unchecked")
    void filtersCountAndPageIdenticallyBeforePaging(TransactionQuery.Sort sort, String order) {
        var query = new TransactionQuery(EXPENSE, category, new DateRange(date, date), 1, 2, sort);
        String where = "scope = FAMILY and familyGroupId = :owner and type = :type and categoryId = :category"
                + " and entryDate >= :startDate and entryDate <= :endDate";
        var params = Map.<String, Object>of("owner", family, "category", category, "type", EXPENSE,
                "startDate", date, "endDate", date);
        PanacheQuery<TransactionJpaEntity> result = mock(PanacheQuery.class);
        when(rows.count(where, params)).thenReturn(3L);
        when(rows.find(where + " order by " + order + ", id asc", params)).thenReturn(result);
        when(result.page(1, 2)).thenReturn(result);
        when(result.list()).thenReturn(List.of(TransactionMapper.toEntity(shared)));
        var page = adapter.listFamily(family, query);
        assertEquals(3L, page.totalElements());
        assertEquals(List.of(shared), page.items());
    }

    @Test
    void outOfRangePageDoesNotOverflowOrReadRows() {
        var query = new TransactionQuery(null, null, null, Integer.MAX_VALUE, 100, null);
        when(rows.count("scope = PERSONAL and userId = :owner", Map.of("owner", actor))).thenReturn(5L);
        var page = adapter.listPersonal(actor, query);
        assertTrue(page.items().isEmpty());
        assertEquals(5, page.totalElements());
    }

    @ParameterizedTest
    @CsvSource({"23503,transactions_personal_category_fk,CONFLICT",
            "23503,transactions_family_category_fk,CONFLICT",
            "23503,transactions_created_by_fkey,PERSISTENCE_FAILURE",
            "23505,transactions_personal_category_fk,PERSISTENCE_FAILURE"})
    void mapsOnlyCategoryForeignKeyRaces(String state, String name, TransactionException.Reason reason) {
        var violation = mock(ConstraintViolationException.class);
        when(violation.getSQLState()).thenReturn(state);
        when(violation.getConstraintName()).thenReturn(name);
        doThrow(new RuntimeException("private", violation)).when(rows).persistAndFlush(any(TransactionJpaEntity.class));
        var failure = assertThrows(TransactionException.class, () -> adapter.insertPersonal(actor, personal));
        assertEquals(reason, failure.reason());
        assertNull(failure.getCause());
    }
}
