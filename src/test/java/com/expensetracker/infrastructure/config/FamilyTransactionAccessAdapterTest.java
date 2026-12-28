package com.expensetracker.infrastructure.config;

import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.usecase.AuthorizeFamilyAccess;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.model.TransactionCommand;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.application.usecase.*;
import com.expensetracker.transaction.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.FAMILY;
import static com.expensetracker.shared.domain.TransactionType.EXPENSE;
import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FamilyTransactionAccessAdapterTest {
    private final UUID owner = UUID.randomUUID();
    private final UUID author = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final FamilyGroup group = FamilyGroup.create(family, "Home", owner, Instant.EPOCH);
    private final FamilyGroupRepository groups = mock(FamilyGroupRepository.class);
    private final FamilyTransactionAccessAdapter access = new FamilyTransactionAccessAdapter(new AuthorizeFamilyAccess(groups));
    private final TransactionRepository rows = mock(TransactionRepository.class);
    private final OwnedCategoryReader categories = mock(OwnedCategoryReader.class);
    private final Instant now = Instant.ofEpochSecond(100);
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final GetFamilyTransaction get = new GetFamilyTransaction(access, rows);
    private final UpdateFamilyTransaction update = new UpdateFamilyTransaction(access, rows, categories, clock);
    private final DeleteFamilyTransaction delete = new DeleteFamilyTransaction(access, rows);
    private final Transaction.CategoryReference category =
            new Transaction.CategoryReference(UUID.randomUUID(), FAMILY, family, EXPENSE);
    private final Money amount = new Money(BigDecimal.ONE);
    private final LocalDate day = LocalDate.of(2026, 12, 28);
    private final Transaction entry = Transaction.family(id, family, author, category, "Trip", amount, EXPENSE, day, Instant.EPOCH);
    private final TransactionCommand command = new TransactionCommand("Fare", amount, EXPENSE, category.id(), day);

    private Optional<FamilyMembership> membership(FamilyGroup current, UUID actor, FamilyRole role) {
        var member = new FamilyMember(UUID.randomUUID(), family, actor, role, Instant.EPOCH, null);
        return Optional.of(new FamilyMembership(current, member));
    }

    @Test
    void departureRevokesAuthorAccessButOwnerCanMaintainOriginalRecord() {
        when(groups.findForMember(author, family)).thenReturn(membership(group, author, FamilyRole.MEMBER))
                .thenReturn(Optional.empty());
        when(groups.findForMember(owner, family)).thenReturn(membership(group, owner, FamilyRole.OWNER));
        when(rows.findFamily(family, id)).thenReturn(Optional.of(entry));
        when(categories.findFamily(family, category.id())).thenReturn(Optional.of(category));

        assertEquals(author, get.execute(author, family, id).createdBy());
        assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> get.execute(author, family, id)).reason());
        assertEquals(NOT_FOUND, assertThrows(TransactionException.class,
                () -> update.execute(author, family, id, command)).reason());
        assertEquals(NOT_FOUND, assertThrows(TransactionException.class, () -> delete.execute(author, family, id)).reason());
        verify(rows, times(1)).findFamily(family, id);
        verifyNoInteractions(categories);

        var edited = update.execute(owner, family, id, command);
        assertEquals(author, edited.createdBy());
        assertEquals(Instant.EPOCH, edited.createdAt());
        assertEquals(family, edited.familyGroupId());
        verify(rows).updateFamily(family, entry.update(category, "Fare", amount, EXPENSE, day, now));
        delete.execute(owner, family, id);
        verify(rows).deleteFamily(family, id);
    }

    @Test
    void losingOwnershipImmediatelyRevokesOverride() {
        when(groups.findForMember(owner, family)).thenReturn(membership(group, owner, FamilyRole.OWNER))
                .thenReturn(membership(group, owner, FamilyRole.MEMBER));
        when(rows.findFamily(family, id)).thenReturn(Optional.of(entry));
        when(categories.findFamily(family, category.id())).thenReturn(Optional.of(category));
        update.execute(owner, family, id, command);
        assertEquals(INSUFFICIENT_PERMISSION, assertThrows(TransactionException.class,
                () -> delete.execute(owner, family, id)).reason());
        verify(rows, never()).deleteFamily(any(), any());
    }

    @Test
    void archivePreservesReadsButBlocksAllWritesEvenForOwner() {
        when(groups.findForMember(owner, family)).thenReturn(membership(group.archive(now), owner, FamilyRole.OWNER));
        when(rows.findFamily(family, id)).thenReturn(Optional.of(entry));
        assertEquals(author, get.execute(owner, family, id).createdBy());
        var create = new CreateFamilyTransaction(access, rows, categories, clock);
        assertEquals(ARCHIVED, assertThrows(TransactionException.class, () -> create.execute(owner, family, command)).reason());
        assertEquals(ARCHIVED, assertThrows(TransactionException.class,
                () -> update.execute(owner, family, id, command)).reason());
        assertEquals(ARCHIVED, assertThrows(TransactionException.class, () -> delete.execute(owner, family, id)).reason());
        verify(rows).findFamily(family, id);
        verifyNoMoreInteractions(rows, categories);
    }

    @Test
    void failedMembershipLookupIsSanitizedBeforeAccessingChildren() {
        when(groups.findForMember(author, family)).thenThrow(new IllegalStateException("private details"));
        var list = new ListFamilyTransactions(access, rows, categories);
        var query = TransactionQuery.of(null, category.id(), null, null, null, null);
        var error = assertThrows(TransactionException.class, () -> list.execute(author, family, query));
        assertEquals(PERSISTENCE_FAILURE, error.reason());
        assertNull(error.getCause());
        verifyNoInteractions(rows, categories);
    }
}
