package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.domain.Transaction;
import com.expensetracker.transaction.domain.Transaction.CategoryReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.*;
import static com.expensetracker.shared.domain.TransactionType.*;
import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;
import static com.expensetracker.transaction.application.port.FamilyTransactionAccess.Role.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilyTransactionUseCasesTest {
    private final FamilyTransactionAccess access = mock(FamilyTransactionAccess.class);
    private final TransactionRepository rows = mock(TransactionRepository.class);
    private final OwnedCategoryReader categories = mock(OwnedCategoryReader.class);
    private final Instant now = Instant.parse("2026-12-28T12:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final CreateFamilyTransaction create = new CreateFamilyTransaction(access, rows, categories, clock);
    private final UpdateFamilyTransaction update = new UpdateFamilyTransaction(access, rows, categories, clock);
    private final GetFamilyTransaction get = new GetFamilyTransaction(access, rows);
    private final DeleteFamilyTransaction delete = new DeleteFamilyTransaction(access, rows);
    private final ListFamilyTransactions list = new ListFamilyTransactions(access, rows, categories);
    private final UUID actor = UUID.randomUUID();
    private final UUID author = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final UUID cid = UUID.randomUUID();
    private final CategoryReference category = new CategoryReference(cid, FAMILY, family, EXPENSE);
    private final LocalDate day = LocalDate.of(2026, 12, 28);
    private final Money amount = new Money(BigDecimal.TEN);
    private final TransactionCommand command = new TransactionCommand(" Bus ", amount, EXPENSE, cid, day);
    private final Transaction entry = Transaction.family(id, family, author, category, "Trip", amount, EXPENSE, day, Instant.EPOCH);
    private final TransactionQuery query = TransactionQuery.of(EXPENSE, cid, new DateRange(day, day), 0, 10, null);

    @ParameterizedTest
    @EnumSource(FamilyTransactionAccess.Role.class)
    void createsOnlyForTheAuthorizedFamily(FamilyTransactionAccess.Role role) {
        when(access.requireWrite(actor, family)).thenReturn(role);
        when(categories.findFamily(family, cid)).thenReturn(Optional.of(category));
        var result = create.execute(actor, family, command);
        var saved = ArgumentCaptor.forClass(Transaction.class);
        var order = inOrder(access, categories, rows);
        order.verify(access).requireWrite(actor, family);
        order.verify(categories).findFamily(family, cid);
        order.verify(rows).insertFamily(eq(family), saved.capture());
        assertEquals(Transaction.family(result.id(), family, actor, category, "Bus", amount, EXPENSE, day, now), saved.getValue());
        assertEquals(actor, result.createdBy());
        assertEquals(family, result.familyGroupId());
    }

    @Test
    void activeAuthorCanEditAndDelete() {
        when(access.requireWrite(author, family)).thenReturn(MEMBER);
        when(rows.findFamily(family, id)).thenReturn(Optional.of(entry));
        when(categories.findFamily(family, cid)).thenReturn(Optional.of(category));
        var result = update.execute(author, family, id, command);
        assertEquals("Bus", result.description());
        assertEquals(now, result.updatedAt());
        delete.execute(author, family, id);
        verify(access, times(2)).requireWrite(author, family);
        verify(rows).deleteFamily(family, id);
    }

    @Test
    void memberCanReadButCannotModifyAnotherAuthorsEntry() {
        when(access.requireWrite(actor, family)).thenReturn(MEMBER);
        when(rows.findFamily(family, id)).thenReturn(Optional.of(entry));
        assertEquals(author, get.execute(actor, family, id).createdBy());
        verify(access).requireRead(actor, family);
        assertEquals(INSUFFICIENT_PERMISSION, assertThrows(TransactionException.class,
                () -> update.execute(actor, family, id, command)).reason());
        assertEquals(INSUFFICIENT_PERMISSION, assertThrows(TransactionException.class,
                () -> delete.execute(actor, family, id)).reason());
        verifyNoInteractions(categories);
        verify(rows, never()).updateFamily(any(), any());
        verify(rows, never()).deleteFamily(any(), any());
    }

    @Test
    void authorshipDoesNotGrantAccessThroughAnotherFamily() {
        var other = UUID.randomUUID();
        when(access.requireWrite(author, other)).thenReturn(MEMBER);
        when(rows.findFamily(other, id)).thenReturn(Optional.of(entry));

        assertEquals(NOT_FOUND, assertThrows(TransactionException.class,
                () -> update.execute(author, other, id, command)).reason());
        assertEquals(NOT_FOUND, assertThrows(TransactionException.class,
                () -> delete.execute(author, other, id)).reason());

        var order = inOrder(access, rows);
        order.verify(access).requireWrite(author, other);
        order.verify(rows).findFamily(other, id);
        order.verify(access).requireWrite(author, other);
        order.verify(rows).findFamily(other, id);
        verifyNoMoreInteractions(access, rows, categories);
    }

    @Test
    void ownerCannotOverrideParentOrPrivateScope() {
        when(access.requireWrite(actor, family)).thenReturn(OWNER);
        var other = UUID.randomUUID();
        var foreign = Transaction.family(id, other, actor, new CategoryReference(cid, FAMILY, other, EXPENSE),
                "Trip", amount, EXPENSE, day, now);
        var personal = Transaction.personal(id, actor, new CategoryReference(cid, PERSONAL, actor, EXPENSE),
                "Trip", amount, EXPENSE, day, now);
        var wrongId = Transaction.family(UUID.randomUUID(), family, actor, category, "Trip", amount, EXPENSE, day, now);
        for (var result : List.of(Optional.<Transaction>empty(), Optional.of(foreign), Optional.of(personal), Optional.of(wrongId))) {
            when(rows.findFamily(family, id)).thenReturn(result);
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> get.execute(actor, family, id)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> delete.execute(actor, family, id)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class,
                    () -> update.execute(actor, family, id, command)).reason());
        }
        verifyNoInteractions(categories);
        verify(rows, never()).deleteFamily(any(), any());
    }

    @Test
    void rejectsWrongCategoriesBeforeWritesAndListing() {
        when(access.requireWrite(actor, family)).thenReturn(OWNER);
        when(rows.findFamily(family, id)).thenReturn(Optional.of(entry));
        for (var invalid : List.of(new CategoryReference(cid, PERSONAL, actor, EXPENSE),
                new CategoryReference(cid, FAMILY, UUID.randomUUID(), EXPENSE),
                new CategoryReference(UUID.randomUUID(), FAMILY, family, EXPENSE))) {
            when(categories.findFamily(family, cid)).thenReturn(Optional.of(invalid));
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> create.execute(actor, family, command)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> list.execute(actor, family, query)).reason());
            assertEquals(NOT_FOUND, assertThrows(TransactionException.class,
                    () -> update.execute(actor, family, id, command)).reason());
        }
        when(categories.findFamily(family, cid)).thenReturn(Optional.of(new CategoryReference(cid, FAMILY, family, INCOME)));
        assertThrows(IllegalArgumentException.class, () -> create.execute(actor, family, command));
        assertThrows(IllegalArgumentException.class, () -> update.execute(actor, family, id, command));
        verify(rows, never()).insertFamily(any(), any());
        verify(rows, never()).updateFamily(any(), any());
        verify(rows, never()).listFamily(any(), any());
    }

    @Test
    void listChecksMembershipAndCategoryBeforeFetchingPage() {
        when(categories.findFamily(family, cid)).thenReturn(Optional.of(category));
        when(rows.listFamily(family, query)).thenReturn(new Page<>(List.of(entry), 0, 10, 1));
        var page = list.execute(actor, family, query);
        var order = inOrder(access, categories, rows);
        order.verify(access).requireRead(actor, family);
        order.verify(categories).findFamily(family, cid);
        order.verify(rows).listFamily(family, query);
        assertEquals(author, page.items().getFirst().createdBy());
        assertEquals(family, page.items().getFirst().familyGroupId());
        assertEquals(1, page.totalPages());
    }

    @Test
    void suppressesWrongScopeUnorderedAndOutOfRangePages() {
        var privateRow = Transaction.personal(id, actor, new CategoryReference(cid, PERSONAL, actor, EXPENSE),
                "Trip", amount, EXPENSE, day, now);
        var late = entry.update(category, "X", amount, EXPENSE, day.plusDays(1), now);
        when(categories.findFamily(family, cid)).thenReturn(Optional.of(category));
        for (var items : List.of(List.of(privateRow), List.of(entry, entry), List.of(late))) {
            when(rows.listFamily(family, query)).thenReturn(new Page<>(items, 0, 10, items.size()));
            assertEquals(PERSISTENCE_FAILURE, assertThrows(TransactionException.class,
                    () -> list.execute(actor, family, query)).reason());
        }
    }

    @Test
    void noChildLookupForInvalidContextOrMissingRole() {
        assertThrows(IllegalArgumentException.class, () -> get.execute(null, family, id));
        assertThrows(IllegalArgumentException.class, () -> list.execute(actor, null, query));
        assertEquals(PERSISTENCE_FAILURE, assertThrows(TransactionException.class,
                () -> delete.execute(actor, family, id)).reason());
        verifyNoInteractions(rows, categories);
    }
}
