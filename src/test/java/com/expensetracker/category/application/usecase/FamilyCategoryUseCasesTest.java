package com.expensetracker.category.application.usecase;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.application.model.FamilyCategoryResult;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.category.application.port.FamilyCategoryAccess;
import com.expensetracker.category.domain.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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

class FamilyCategoryUseCasesTest {
    private final FamilyCategoryAccess access = mock(FamilyCategoryAccess.class);
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final CategoryUsageReader usage = mock(CategoryUsageReader.class);
    private final UUID actor = UUID.randomUUID();
    private final UUID creator = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final Instant now = Instant.parse("2026-12-28T12:00:00Z");
    private final Category food = Category.family(id, family, creator, "Food", EXPENSE, Instant.EPOCH);

    private final CreateFamilyCategory create = new CreateFamilyCategory(access, categories,
            Clock.fixed(now, ZoneOffset.UTC));
    private final ListFamilyCategories list = new ListFamilyCategories(access, categories);
    private final GetFamilyCategory get = new GetFamilyCategory(access, categories);
    private final UpdateFamilyCategory update = new UpdateFamilyCategory(access, categories, usage);
    private final DeleteFamilyCategory delete = new DeleteFamilyCategory(access, categories, usage);

    private void fails(CategoryException.Reason reason, Executable operation) {
        assertEquals(reason, assertThrows(CategoryException.class, operation).reason());
    }

    @Test
    void creationChecksWritePermissionBeforeCheckingTheFamilyNameKey() {
        var result = create.execute(actor, family, "  FoOd ", EXPENSE);
        assertEquals(new FamilyCategoryResult(result.id(), family, "FoOd", EXPENSE, actor, now), result);
        var order = inOrder(access, categories);
        order.verify(access).requireWrite(actor, family);
        order.verify(categories).existsOtherFamily(family, EXPENSE, "food", result.id());
        order.verify(categories).insertFamily(Category.family(result.id(), family, actor, "FoOd", EXPENSE, now));
    }

    @Test
    void duplicateIsSpecificToFamilyAndType() {
        when(categories.existsOtherFamily(eq(family), eq(EXPENSE), eq("food"), any(UUID.class))).thenReturn(true);
        fails(DUPLICATE_NAME, () -> create.execute(actor, family, " FOOD ", EXPENSE));
        verify(categories, never()).insertFamily(any());
        assertEquals(other, create.execute(actor, other, "Food", EXPENSE).familyGroupId());
        assertEquals(INCOME, create.execute(actor, family, "Food", INCOME).type());
    }

    @Test
    void listFiltersByScopeOwnerAndOptionalType() {
        var pay = Category.family(UUID.randomUUID(), family, actor, "Pay", INCOME, now);
        var rows = List.of(food, pay, Category.personal(UUID.randomUUID(), actor, "Private", EXPENSE, now),
                Category.family(UUID.randomUUID(), other, actor, "Other", EXPENSE, now));
        when(categories.listFamily(family, null)).thenReturn(rows);
        when(categories.listFamily(family, EXPENSE)).thenReturn(rows);
        var all = list.execute(actor, family, null);
        assertEquals(List.of(FamilyCategoryResult.from(food), FamilyCategoryResult.from(pay)), all);
        assertThrows(UnsupportedOperationException.class, all::clear);
        assertEquals(List.of(FamilyCategoryResult.from(food)), list.execute(actor, family, EXPENSE));
        assertTrue(list.execute(actor, other, null).isEmpty());
        verify(access, times(2)).requireRead(actor, family);
        verify(access).requireRead(actor, other);
    }

    @Test
    void membershipIsRecheckedBeforeEveryRead() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(food));
        doNothing().doThrow(new CategoryException(NOT_FOUND)).when(access).requireRead(actor, family);
        assertEquals(FamilyCategoryResult.from(food), get.execute(actor, family, id));
        fails(NOT_FOUND, () -> get.execute(actor, family, id));
        fails(NOT_FOUND, () -> list.execute(actor, family, null));
        verify(categories).findFamily(family, id);
        verifyNoMoreInteractions(categories);
    }

    @ParameterizedTest
    @EnumSource(value = CategoryException.Reason.class, names = {"NOT_FOUND", "ARCHIVED", "INSUFFICIENT_PERMISSION"})
    void deniedWritesStopBeforeAnyCategoryOrUsageLookup(CategoryException.Reason reason) {
        doThrow(new CategoryException(reason)).when(access).requireWrite(actor, family);
        fails(reason, () -> create.execute(actor, family, "Food", EXPENSE));
        fails(reason, () -> update.execute(actor, family, id, "Pay", INCOME));
        fails(reason, () -> delete.execute(actor, family, id));
        verifyNoInteractions(categories, usage);
    }

    @Test
    void inaccessibleRowsAreIndistinguishableFromMissingRowsEvenForTheirAuthor() {
        var personal = Category.personal(id, actor, "Private", EXPENSE, now);
        var foreign = Category.family(id, other, actor, "Foreign", EXPENSE, now);
        var wrongId = Category.family(UUID.randomUUID(), family, actor, "Other", EXPENSE, now);
        for (var row : List.of(Optional.<Category>empty(), Optional.of(personal), Optional.of(foreign),
                Optional.of(wrongId))) {
            when(categories.findFamily(family, id)).thenReturn(row);
            fails(NOT_FOUND, () -> get.execute(actor, family, id));
            fails(NOT_FOUND, () -> update.execute(actor, family, id, "Pay", INCOME));
            fails(NOT_FOUND, () -> delete.execute(actor, family, id));
        }
        verifyNoInteractions(usage);
        verify(categories, never()).updateFamily(any());
        verify(categories, never()).deleteFamily(any(), any());
    }

    @Test
    void memberCanRenameAnotherAuthorsCategoryWithoutChangingHistory() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(food));
        var renamed = update.execute(actor, family, id, " FOOD ", EXPENSE);
        assertEquals(new FamilyCategoryResult(id, family, "FOOD", EXPENSE, creator, Instant.EPOCH), renamed);
        verify(categories).existsOtherFamily(family, EXPENSE, "food", id);
        verify(categories).updateFamily(food.update("FOOD", EXPENSE, false));
        verifyNoInteractions(usage);
    }

    @Test
    void typeChangeUsesTargetTypeForDuplicateCheck() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(food));
        when(categories.existsOtherFamily(family, INCOME, "pay", id)).thenReturn(true);
        fails(DUPLICATE_NAME, () -> update.execute(actor, family, id, "Pay", INCOME));
        verify(categories, never()).updateFamily(any());
    }

    @Test
    void referencedCategoryCannotChangeTypeOrBeDeleted() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(food));
        when(usage.isFamilyReferenced(family, id)).thenReturn(true);
        fails(IN_USE, () -> update.execute(actor, family, id, "Pay", INCOME));
        fails(IN_USE, () -> delete.execute(actor, family, id));
        verify(categories, never()).updateFamily(any());
        verify(categories, never()).deleteFamily(any(), any());
    }

    @Test
    void unusedCategoryCanChangeType() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(food));
        update.execute(actor, family, id, "Pay", INCOME);
        var order = inOrder(access, categories, usage);
        order.verify(access).requireWrite(actor, family);
        order.verify(categories).findFamily(family, id);
        order.verify(usage).isFamilyReferenced(family, id);
        order.verify(categories).updateFamily(food.update("Pay", INCOME, false));
    }

    @Test
    void deletionIsScopedToTheAuthorizedFamily() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(food));
        delete.execute(actor, family, id);
        var order = inOrder(access, categories, usage);
        order.verify(access).requireWrite(actor, family);
        order.verify(categories).findFamily(family, id);
        order.verify(usage).isFamilyReferenced(family, id);
        order.verify(categories).deleteFamily(family, id);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "bad\0name"})
    void invalidNamesNeverReachInsert(String name) {
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, family, name, EXPENSE));
        verifyNoInteractions(categories);
    }

    @Test
    void missingContextOrRequiredFieldsPreventStorageAccess() {
        assertThrows(IllegalArgumentException.class, () -> list.execute(null, family, null));
        assertThrows(IllegalArgumentException.class, () -> get.execute(actor, null, id));
        assertThrows(IllegalArgumentException.class, () -> delete.execute(actor, family, null));
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, family, "Food", null));
        assertThrows(IllegalArgumentException.class, () -> update.execute(actor, family, id, "Food", null));
        verifyNoInteractions(categories, usage);
    }

    @Test
    void usageFailurePreventsDeletionAndConcurrentDuplicateRemainsDistinct() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(food));
        when(usage.isFamilyReferenced(family, id)).thenThrow(new IllegalStateException("private"));
        fails(PERSISTENCE_FAILURE, () -> delete.execute(actor, family, id));
        verify(categories, never()).deleteFamily(any(), any());
        doThrow(new CategoryException(DUPLICATE_NAME)).when(categories).insertFamily(any());
        fails(DUPLICATE_NAME, () -> create.execute(actor, family, "Food", EXPENSE));
    }
}
