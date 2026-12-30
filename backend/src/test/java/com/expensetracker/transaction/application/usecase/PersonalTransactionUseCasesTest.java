package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.domain.Transaction;
import com.expensetracker.transaction.domain.Transaction.CategoryReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.*;
import static com.expensetracker.shared.domain.TransactionType.*;
import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersonalTransactionUseCasesTest {
    private final TransactionRepository rows = mock(TransactionRepository.class);
    private final OwnedCategoryReader categories = mock(OwnedCategoryReader.class);
    private final Instant now = Instant.parse("2026-12-28T12:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final CreateTransaction create = new CreateTransaction(rows, categories, clock);
    private final UpdateTransaction update = new UpdateTransaction(rows, categories, clock);
    private final DeleteTransaction delete = new DeleteTransaction(rows);
    private final GetTransaction get = new GetTransaction(rows);
    private final ListTransactions list = new ListTransactions(rows, categories);
    private final UUID actor = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();
    private final CategoryReference category = new CategoryReference(categoryId, PERSONAL, actor, EXPENSE);
    private final CategoryReference foreign = new CategoryReference(categoryId, PERSONAL, other, EXPENSE);
    private final CategoryReference shared = new CategoryReference(categoryId, FAMILY, other, EXPENSE);
    private final LocalDate date = LocalDate.of(2026, 12, 15);
    private final Money money = new Money(new BigDecimal("17.25"));
    private final TransactionCommand command = new TransactionCommand(" Lunch ", money, EXPENSE, categoryId, date);
    private final Transaction entry = Transaction.personal(id, actor, category, "Bus", money, EXPENSE, date, now.minusSeconds(1));
    private final TransactionQuery query = TransactionQuery.of(EXPENSE, categoryId, new DateRange(date, date), null, null, null);

    @Test
    void createsPrivateEntryWithGeneratedIdAndServerTime() {
        when(categories.findPersonal(actor, categoryId)).thenReturn(Optional.of(category));
        var result = create.execute(actor, command);
        var saved = ArgumentCaptor.forClass(Transaction.class);
        verify(rows).insertPersonal(eq(actor), saved.capture());
        assertEquals(Transaction.personal(result.id(), actor, category, "Lunch", money, EXPENSE, date, now), saved.getValue());
        assertEquals(money.value(), result.amount());
        assertEquals(now, result.createdAt());
        assertFalse(result.toString().contains("Lunch"));
    }

    @Test
    void readsAndDeletesOnlyWithinActorScope() {
        when(rows.findPersonal(actor, id)).thenReturn(Optional.of(entry));
        assertEquals("Bus", get.execute(actor, id).description());
        delete.execute(actor, id);
        verify(rows).deletePersonal(actor, id);
        verifyNoInteractions(categories);
    }

    @Test
    void updateRechecksReplacementCategoryAndRetainsIdentity() {
        when(rows.findPersonal(actor, id)).thenReturn(Optional.of(entry));
        var replacement = new CategoryReference(UUID.randomUUID(), PERSONAL, actor, INCOME);
        when(categories.findPersonal(actor, replacement.id())).thenReturn(Optional.of(replacement));
        var change = new TransactionCommand("Refund", money, INCOME, replacement.id(), date);
        var result = update.execute(actor, id, change);
        verify(rows).updatePersonal(actor, entry.update(replacement, "Refund", money, INCOME, date, now));
        assertEquals(entry.createdAt(), result.createdAt());
        assertEquals(now, result.updatedAt());
        assertEquals(replacement.id(), result.categoryId());
    }

    @Test
    void hidesAbsentForeignFamilyAndWrongIdRowsBeforeCategoryLookup() {
        var privateRow = Transaction.personal(id, other, foreign, "X", money, EXPENSE, date, now);
        var familyRow = Transaction.family(id, other, actor, shared, "X", money, EXPENSE, date, now);
        var wrongId = Transaction.personal(UUID.randomUUID(), actor, category, "X", money, EXPENSE, date, now);
        for (var value : List.of(Optional.<Transaction>empty(), Optional.of(privateRow),
                Optional.of(familyRow), Optional.of(wrongId))) {
            when(rows.findPersonal(actor, id)).thenReturn(value);
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> get.execute(actor, id)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> update.execute(actor, id, command)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> delete.execute(actor, id)).reason());
        }
        verifyNoInteractions(categories);
        verify(rows, never()).deletePersonal(any(), any());
        verify(rows, never()).updatePersonal(any(), any());
    }

    @Test
    void categoryMustBeVisibleAndMatchRequestedIdOnWritesAndFilters() {
        when(rows.findPersonal(actor, id)).thenReturn(Optional.of(entry));
        var wrong = new CategoryReference(UUID.randomUUID(), PERSONAL, actor, EXPENSE);
        for (var value : List.of(Optional.<CategoryReference>empty(), Optional.of(foreign),
                Optional.of(shared), Optional.of(wrong))) {
            when(categories.findPersonal(actor, categoryId)).thenReturn(value);
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> create.execute(actor, command)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> update.execute(actor, id, command)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> list.execute(actor, query)).reason());
        }
        verify(rows, never()).insertPersonal(any(), any());
        verify(rows, never()).updatePersonal(any(), any());
        verify(rows, never()).listPersonal(any(), any());
    }

    @Test
    void incompatibleTypeRejectsWritesButCombinedFiltersCanReturnEmpty() {
        when(rows.findPersonal(actor, id)).thenReturn(Optional.of(entry));
        when(categories.findPersonal(actor, categoryId))
                .thenReturn(Optional.of(new CategoryReference(categoryId, PERSONAL, actor, INCOME)));
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, command));
        assertThrows(IllegalArgumentException.class, () -> update.execute(actor, id, command));
        verify(rows, never()).insertPersonal(any(), any());
        verify(rows, never()).updatePersonal(any(), any());
        when(rows.listPersonal(actor, query)).thenReturn(new Page<>(List.of(), 0, 20, 0));
        assertEquals(0, list.execute(actor, query).totalPages());
    }

    @ParameterizedTest
    @EnumSource(TransactionQuery.Sort.class)
    void forwardsAllFiltersAndPreservesRepositoryOrderForTies(TransactionQuery.Sort sort) {
        var request = new TransactionQuery(EXPENSE, categoryId, new DateRange(date, date), 1, 2, sort);
        var first = Transaction.personal(new UUID(0, 0), actor, category, "First", money, EXPENSE, date, now);
        when(categories.findPersonal(actor, categoryId)).thenReturn(Optional.of(category));
        when(rows.listPersonal(actor, request)).thenReturn(new Page<>(List.of(first, entry), 1, 2, 5));
        var page = list.execute(actor, request);
        assertEquals(List.of(first.id(), id), page.items().stream().map(item -> item.id()).toList());
        assertEquals(1, page.page());
        assertEquals(2, page.size());
        assertEquals(5, page.totalElements());
        assertEquals(3, page.totalPages());
        assertThrows(UnsupportedOperationException.class, () -> page.items().clear());
    }

    @Test
    void rejectsContaminatedPagesWithoutReturningTotals() {
        var familyRow = Transaction.family(id, other, actor, shared, "X", money, EXPENSE, date, now);
        var privateRow = Transaction.personal(id, other, foreign, "X", money, EXPENSE, date, now);
        var outside = entry.update(category, "X", money, EXPENSE, date.plusDays(1), now);
        when(categories.findPersonal(actor, categoryId)).thenReturn(Optional.of(category));
        for (var bad : List.of(familyRow, privateRow, outside)) {
            when(rows.listPersonal(actor, query)).thenReturn(new Page<>(List.of(entry, bad), 0, 20, 2));
            assertEquals(PERSISTENCE_FAILURE, assertThrows(TransactionException.class, () -> list.execute(actor, query)).reason());
        }
    }

    @Test
    void defaultsToFirstPageWithoutLookingUpACategory() {
        var request = TransactionQuery.of(null, null, null, null, null, null);
        var expected = new TransactionQuery(null, null, new DateRange(null, null), 0, 20, TransactionQuery.Sort.DATE_DESC);
        when(rows.listPersonal(actor, expected)).thenReturn(new Page<>(List.of(), 0, 20, 0));
        assertTrue(list.execute(actor, request).items().isEmpty());
        verifyNoInteractions(categories);
    }

    @Test
    void allOperationsRejectMissingActor() {
        assertThrows(IllegalArgumentException.class, () -> create.execute(null, command));
        assertThrows(IllegalArgumentException.class, () -> update.execute(null, id, command));
        assertThrows(IllegalArgumentException.class, () -> get.execute(null, id));
        assertThrows(IllegalArgumentException.class, () -> delete.execute(null, id));
        assertThrows(IllegalArgumentException.class, () -> list.execute(null, query));
        verifyNoInteractions(rows, categories);
    }

    @Test
    void storageFailuresAreSanitizedAndConcurrentDisappearanceIsPreserved() {
        when(rows.findPersonal(actor, id)).thenReturn(Optional.of(entry));
        doThrow(new TransactionException(NOT_FOUND)).when(rows).deletePersonal(actor, id);
        assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> delete.execute(actor, id)).reason());
        when(categories.findPersonal(actor, categoryId)).thenThrow(new IllegalArgumentException("private"));
        var error = assertThrows(TransactionException.class, () -> create.execute(actor, command));
        assertEquals(PERSISTENCE_FAILURE, error.reason());
        assertNull(error.getCause());
        assertFalse(error.getMessage().contains("private"));
    }
}
