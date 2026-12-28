package com.expensetracker.transaction.domain;

import com.expensetracker.shared.domain.Money;
import com.expensetracker.transaction.domain.Transaction.CategoryReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.*;
import static com.expensetracker.shared.domain.TransactionType.*;
import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {
    private final UUID id = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final CategoryReference personal = new CategoryReference(UUID.randomUUID(), PERSONAL, actor, EXPENSE);
    private final CategoryReference shared = new CategoryReference(UUID.randomUUID(), FAMILY, family, EXPENSE);
    private final Instant now = Instant.parse("2026-12-28T12:00:00Z");
    private final LocalDate date = LocalDate.of(2030, 1, 1);
    private final Money amount = new Money(new BigDecimal("45.67"));

    private Transaction expense(CategoryReference category, String description) {
        return Transaction.personal(id, actor, category, description, amount, EXPENSE, date, now);
    }

    @Test
    void personalEntryUsesActorAndAllowsFutureDate() {
        var entry = expense(personal, "  Bus  ticket  ");
        assertEquals(actor, entry.userId());
        assertEquals(actor, entry.createdBy());
        assertNull(entry.familyGroupId());
        assertEquals(personal.id(), entry.categoryId());
        assertEquals(date, entry.date());
        assertEquals(now, entry.updatedAt());
        assertEquals("Bus  ticket", entry.description());
        assertEquals("Transaction[id=" + id + "]", entry.toString());
    }

    @Test
    void familyEditPreservesAuthorAndIdentityAndReplacesMutableFields() {
        var original = Transaction.family(id, family, actor, shared, "Ticket", amount, EXPENSE, date, now);
        var income = new CategoryReference(UUID.randomUUID(), FAMILY, family, INCOME);
        var replacement = new Money(BigDecimal.TEN);
        var edited = original.update(income, " Refund ", replacement, INCOME, date.plusDays(1), now.plusSeconds(1));
        assertEquals(id, edited.id());
        assertNull(edited.userId());
        assertEquals(family, edited.familyGroupId());
        assertEquals(actor, edited.createdBy());
        assertEquals(now, edited.createdAt());
        assertEquals(now.plusSeconds(1), edited.updatedAt());
        assertEquals(income.id(), edited.categoryId());
        assertEquals(INCOME, edited.type());
        assertEquals("Refund", edited.description());
        assertEquals(replacement, edited.amount());
        assertEquals(date.plusDays(1), edited.date());
        assertEquals(shared, original.category());
        assertEquals("Ticket", original.description());
    }

    @Test
    void rejectsMissingMixedOrImpersonatedOwners() {
        for (var scope : java.util.List.of(PERSONAL, FAMILY)) {
            var category = scope == PERSONAL ? personal : shared;
            assertThrows(IllegalArgumentException.class, () -> new Transaction(id, scope, null, null,
                    category, "X", amount, EXPENSE, date, actor, now, now));
            assertThrows(IllegalArgumentException.class, () -> new Transaction(id, scope, actor, family,
                    category, "X", amount, EXPENSE, date, actor, now, now));
        }
        assertThrows(IllegalArgumentException.class, () -> new Transaction(id, PERSONAL, actor, null,
                personal, "X", amount, EXPENSE, date, UUID.randomUUID(), now, now));
    }

    @Test
    void rejectsForeignOwnersWrongScopeEvenWithSameUuidAndWrongType() {
        for (var invalid : java.util.List.of(new CategoryReference(id, PERSONAL, UUID.randomUUID(), EXPENSE),
                new CategoryReference(id, FAMILY, actor, EXPENSE), new CategoryReference(id, PERSONAL, actor, INCOME))) {
            assertThrows(IllegalArgumentException.class, () -> expense(invalid, "X"));
        }
        var entry = Transaction.family(id, family, actor, shared, "X", amount, EXPENSE, date, now);
        var foreign = new CategoryReference(id, FAMILY, UUID.randomUUID(), EXPENSE);
        assertThrows(IllegalArgumentException.class, () -> entry.update(foreign, "X", amount, EXPENSE, date, now));
        assertThrows(IllegalArgumentException.class, () -> entry.update(shared, "X", amount, INCOME, date, now));
    }

    @Test
    void checksUnicodeLengthAfterTrimming() {
        var symbol = Character.toString(0x1F68C);
        assertEquals(symbol, expense(personal, symbol).description());
        assertEquals(symbol.repeat(255), expense(personal, " " + symbol.repeat(255) + " ").description());
        assertThrows(IllegalArgumentException.class, () -> expense(personal, symbol.repeat(256)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t ", "\u2003", "a\0b", "\uD800"})
    void rejectsInvalidDescriptions(String description) {
        assertThrows(IllegalArgumentException.class, () -> expense(personal, description));
    }

    @Test
    void requiresCategoryAmountTypeAndDateAndChecksAuditTime() {
        var entry = expense(personal, "X");
        assertThrows(NullPointerException.class, () -> expense(null, "X"));
        assertThrows(NullPointerException.class, () -> entry.update(personal, "X", null, EXPENSE, date, now));
        assertThrows(NullPointerException.class, () -> entry.update(personal, "X", amount, null, date, now));
        assertThrows(NullPointerException.class, () -> entry.update(personal, "X", amount, EXPENSE, null, now));
        assertThrows(IllegalArgumentException.class, () -> entry.update(personal, "X", amount, EXPENSE, date, now.minusSeconds(1)));
    }
}
