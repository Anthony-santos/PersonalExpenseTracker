package com.expensetracker.category.persistence;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.domain.Category;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.expensetracker.category.application.exception.CategoryException.Reason.*;
import static com.expensetracker.shared.domain.TransactionType.EXPENSE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CategoryPersistenceAdapterTest {
    private final CategoryPanacheRepository rows = mock(CategoryPanacheRepository.class);
    private final CategoryPersistenceAdapter adapter = new CategoryPersistenceAdapter(rows);
    private final UUID actor = UUID.randomUUID();
    private final UUID group = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Category personal = Category.personal(id, actor, "Food", EXPENSE, Instant.now());
    private final Category family = Category.family(id, group, actor, "Food", EXPENSE, Instant.now());

    @Test
    void insertsPreserveBothOwnersCreatorAndTime() {
        adapter.insertPersonal(personal);
        adapter.insertFamily(family);
        var capture = ArgumentCaptor.forClass(CategoryJpaEntity.class);
        verify(rows, times(2)).persistAndFlush(capture.capture());
        assertEquals(List.of(personal, family), capture.getAllValues().stream().map(CategoryMapper::toDomain).toList());
    }

    @Test
    void rejectsMixedOwnershipOnRead() {
        var row = CategoryMapper.toEntity(family);
        row.userId = actor;
        assertThrows(IllegalArgumentException.class, () -> CategoryMapper.toDomain(row));
    }

    @Test
    void rejectsWrongWriteScopeBeforeStorage() {
        assertThrows(CategoryException.class, () -> adapter.insertFamily(personal));
        assertThrows(CategoryException.class, () -> adapter.insertPersonal(family));
        assertThrows(CategoryException.class, () -> adapter.updateFamily(personal));
        assertThrows(CategoryException.class, () -> adapter.updatePersonal(family));
        verifyNoInteractions(rows);
    }

    @Test
    void listFiltersByScopeOwnerAndOptionalType() {
        when(rows.list("scope = PERSONAL and userId = ?1 order by id", actor))
                .thenReturn(List.of(CategoryMapper.toEntity(personal)));
        when(rows.list("scope = FAMILY and familyGroupId = ?1 and type = ?2 order by id", group, EXPENSE))
                .thenReturn(List.of(CategoryMapper.toEntity(family)));
        assertEquals(List.of(personal), adapter.listPersonal(actor, null));
        assertEquals(List.of(family), adapter.listFamily(group, EXPENSE));
    }

    @Test
    void excludesSelfWithinOwnerAndType() {
        when(rows.count("scope = PERSONAL and userId = ?1 and type = ?2 and lower(trim(name)) = ?3 and id <> ?4",
                actor, EXPENSE, "food", id)).thenReturn(1L);
        assertTrue(adapter.existsOtherPersonal(actor, EXPENSE, "food", id));
        assertFalse(adapter.existsOtherFamily(group, EXPENSE, "food", id));
        verify(rows).count("scope = FAMILY and familyGroupId = ?1 and type = ?2 and lower(trim(name)) = ?3 and id <> ?4",
                group, EXPENSE, "food", id);
    }

    @Test
    void missingRowsDuringMutationAreHidden() {
        assertEquals(NOT_FOUND, assertThrows(CategoryException.class, () -> adapter.updateFamily(family)).reason());
        verify(rows).update("set name = ?3, type = ?4 where scope = FAMILY and familyGroupId = ?1 and id = ?2",
                group, id, "Food", EXPENSE);
        assertEquals(NOT_FOUND, assertThrows(CategoryException.class, () -> adapter.deletePersonal(actor, id)).reason());
        verify(rows).delete("scope = PERSONAL and userId = ?1 and id = ?2", actor, id);
    }

    @ParameterizedTest
    @CsvSource({"transactions_personal_category_fk,IN_USE", "transactions_family_category_fk,IN_USE",
            "unrelated_fk,PERSISTENCE_FAILURE"})
    void handlesConcurrentReferencesDuringDelete(String constraint, CategoryException.Reason expected) {
        var violation = mock(ConstraintViolationException.class);
        when(violation.getSQLState()).thenReturn("23503");
        when(violation.getConstraintName()).thenReturn(constraint);
        when(rows.delete("scope = PERSONAL and userId = ?1 and id = ?2", actor, id)).thenThrow(violation);
        assertEquals(expected, assertThrows(CategoryException.class, () -> adapter.deletePersonal(actor, id)).reason());
    }

    @ParameterizedTest
    @CsvSource({
            "23505,categories_personal_name_uq,DUPLICATE_NAME",
            "23505,categories_family_name_uq,DUPLICATE_NAME",
            "23505,categories_pkey,PERSISTENCE_FAILURE",
            "23503,categories_family_name_uq,PERSISTENCE_FAILURE"
    })
    void translatesOnlyNameConflicts(String state, String constraint, CategoryException.Reason expected) {
        var violation = mock(ConstraintViolationException.class);
        when(violation.getSQLState()).thenReturn(state);
        when(violation.getConstraintName()).thenReturn(constraint);
        doThrow(new RuntimeException("database details", violation)).when(rows).persistAndFlush(any(CategoryJpaEntity.class));
        var failure = assertThrows(CategoryException.class, () -> adapter.insertFamily(family));
        assertEquals(expected, failure.reason());
        assertNull(failure.getCause());
        assertEquals(expected.name(), failure.getMessage());
    }
}
