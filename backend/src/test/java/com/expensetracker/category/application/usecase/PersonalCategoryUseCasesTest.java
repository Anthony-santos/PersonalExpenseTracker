package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.application.model.CategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.category.domain.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.category.application.exception.CategoryException.Reason.*;
import static com.expensetracker.shared.domain.TransactionType.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersonalCategoryUseCasesTest {
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final CategoryUsageReader usage = mock(CategoryUsageReader.class);
    private final Instant now = Instant.parse("2026-12-28T12:00:00Z");
    private final UUID actor = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Category food = Category.personal(id, actor, "Food", EXPENSE, Instant.EPOCH);
    private final Category foreign = Category.personal(id, UUID.randomUUID(), "Other", EXPENSE, now);
    private final Category shared = Category.family(id, UUID.randomUUID(), actor, "Shared", EXPENSE, now);

    private final CreateCategory create = new CreateCategory(categories, Clock.fixed(now, ZoneOffset.UTC));
    private final ListCategories list = new ListCategories(categories);
    private final GetCategory get = new GetCategory(categories);
    private final UpdateCategory update = new UpdateCategory(categories, usage);
    private final DeleteCategory delete = new DeleteCategory(categories, usage);

    private void fails(CategoryException.Reason reason, Executable operation) {
        assertEquals(reason, assertThrows(CategoryException.class, operation).reason());
    }

    @Test
    void createsPrivateCategoryWithActorAsOwnerAndAuthor() {
        var result = create.execute(actor, "  Mixed Case  ", INCOME);
        assertNotNull(result.id());
        assertEquals(new CategoryResult(result.id(), "Mixed Case", INCOME, now), result);
        var order = inOrder(categories);
        order.verify(categories).existsOtherPersonal(actor, INCOME, "mixed case", result.id());
        order.verify(categories).insertPersonal(Category.personal(result.id(), actor, "Mixed Case", INCOME, now));
        assertNotEquals(result.id(), create.execute(actor, "Mixed Case", EXPENSE).id());
        verify(categories).existsOtherPersonal(eq(actor), eq(EXPENSE), eq("mixed case"), any(UUID.class));
    }

    @Test
    void rejectsCaseInsensitiveDuplicateBeforeInsert() {
        when(categories.existsOtherPersonal(eq(actor), eq(EXPENSE), eq("food"), any(UUID.class))).thenReturn(true);
        fails(DUPLICATE_NAME, () -> create.execute(actor, " FoOD ", EXPENSE));
        verify(categories, never()).insertPersonal(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "bad\0name"})
    void invalidNameNeverReachesInsert(String name) {
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, name, EXPENSE));
        verifyNoInteractions(categories);
    }

    @Test
    void rejectsMissingActorCategoryIdAndRequiredType() {
        assertThrows(IllegalArgumentException.class, () -> create.execute(null, "Food", EXPENSE));
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, "Food", null));
        assertThrows(IllegalArgumentException.class, () -> list.execute(null, null));
        assertThrows(IllegalArgumentException.class, () -> get.execute(actor, null));
        assertThrows(IllegalArgumentException.class, () -> update.execute(actor, id, "Food", null));
        assertThrows(IllegalArgumentException.class, () -> delete.execute(null, id));
        verifyNoInteractions(categories, usage);
    }

    @Test
    void listIsImmutableAndExcludesForeignAndFamilyCategoriesEvenWhenAuthoredByActor() {
        var pay = Category.personal(UUID.randomUUID(), actor, "Pay", INCOME, now);
        when(categories.listPersonal(actor, null)).thenReturn(List.of(food, pay, foreign, shared));
        var result = list.execute(actor, null);
        assertEquals(List.of(CategoryResult.from(food), CategoryResult.from(pay)), result);
        assertThrows(UnsupportedOperationException.class, result::clear);
        when(categories.listPersonal(actor, INCOME)).thenReturn(List.of(food, pay));
        assertEquals(List.of(CategoryResult.from(pay)), list.execute(actor, INCOME));
        assertTrue(list.execute(actor, EXPENSE).isEmpty());
    }

    @Test
    void retrievesOnlyPublicCategoryFields() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        assertEquals(new CategoryResult(id, "Food", EXPENSE, Instant.EPOCH), get.execute(actor, id));
        verify(categories).findPersonal(actor, id);
    }

    @Test
    void missingForeignWrongIdAndFamilyRowsAreIndistinguishable() {
        var wrongId = Category.personal(UUID.randomUUID(), actor, "Other", EXPENSE, now);
        for (var row : List.of(Optional.<Category>empty(), Optional.of(foreign), Optional.of(shared), Optional.of(wrongId))) {
            when(categories.findPersonal(actor, id)).thenReturn(row);
            fails(NOT_FOUND, () -> get.execute(actor, id));
            fails(NOT_FOUND, () -> update.execute(actor, id, "New", INCOME));
            fails(NOT_FOUND, () -> delete.execute(actor, id));
        }
        verifyNoInteractions(usage);
        verify(categories, never()).updatePersonal(any());
        verify(categories, never()).deletePersonal(any(), any());
    }

    @Test
    void caseOnlyRenameExcludesSelfAndDoesNotRequireUsageLookup() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        var result = update.execute(actor, id, " FOOD ", EXPENSE);
        assertEquals(new CategoryResult(id, "FOOD", EXPENSE, food.createdAt()), result);
        verify(categories).existsOtherPersonal(actor, EXPENSE, "food", id);
        verify(categories).updatePersonal(Category.personal(id, actor, "FOOD", EXPENSE, food.createdAt()));
        verifyNoInteractions(usage);
    }

    @Test
    void checksNewTypeForDuplicates() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        when(categories.existsOtherPersonal(actor, INCOME, "pay", id)).thenReturn(true);
        fails(DUPLICATE_NAME, () -> update.execute(actor, id, " Pay ", INCOME));
        verify(categories, never()).updatePersonal(any());
    }

    @Test
    void unusedCategoryCanChangeTypeWithoutChangingHistory() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        update.execute(actor, id, "Pay", INCOME);
        var order = inOrder(categories, usage);
        order.verify(categories).findPersonal(actor, id);
        order.verify(usage).isPersonalReferenced(actor, id);
        order.verify(categories).updatePersonal(Category.personal(id, actor, "Pay", INCOME, Instant.EPOCH));
    }

    @Test
    void referencedCategoryCannotChangeTypeOrBeDeleted() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        when(usage.isPersonalReferenced(actor, id)).thenReturn(true);
        fails(IN_USE, () -> update.execute(actor, id, "Pay", INCOME));
        fails(IN_USE, () -> delete.execute(actor, id));
        verify(categories, never()).updatePersonal(any());
        verify(categories, never()).deletePersonal(any(), any());
    }

    @Test
    void deletionChecksOwnershipThenUsageBeforeWriting() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        delete.execute(actor, id);
        var order = inOrder(categories, usage);
        order.verify(categories).findPersonal(actor, id);
        order.verify(usage).isPersonalReferenced(actor, id);
        order.verify(categories).deletePersonal(actor, id);
    }

    @Test
    void usageFailureBlocksDeletionAndSanitizesDiagnostics() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        when(usage.isPersonalReferenced(actor, id)).thenThrow(new IllegalArgumentException("private"));
        var failure = assertThrows(CategoryException.class, () -> delete.execute(actor, id));
        assertEquals(PERSISTENCE_FAILURE, failure.reason());
        assertNull(failure.getCause());
        assertFalse(failure.getMessage().contains("private"));
        verify(categories, never()).deletePersonal(any(), any());
    }

    @Test
    void retainsExpectedConcurrentWriteConflicts() {
        doThrow(new CategoryException(DUPLICATE_NAME)).when(categories).insertPersonal(any());
        fails(DUPLICATE_NAME, () -> create.execute(actor, "Food", EXPENSE));
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(food));
        doThrow(new CategoryException(IN_USE)).when(categories).deletePersonal(actor, id);
        fails(IN_USE, () -> delete.execute(actor, id));
    }

    @Test
    void distinguishesStorageFailuresFromMissingOrInvalidInput() {
        when(categories.findPersonal(actor, id)).thenThrow(new IllegalStateException("private"));
        fails(PERSISTENCE_FAILURE, () -> get.execute(actor, id));
        doThrow(new IllegalArgumentException("private")).when(categories).insertPersonal(any());
        fails(PERSISTENCE_FAILURE, () -> create.execute(actor, "Food", EXPENSE));
    }
}
