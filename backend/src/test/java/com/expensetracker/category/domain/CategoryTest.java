package com.expensetracker.category.domain;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.shared.domain.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.*;
import static com.expensetracker.shared.domain.TransactionType.*;
import static org.junit.jupiter.api.Assertions.*;

class CategoryTest {
    private final UUID id = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final Instant at = Instant.parse("2026-12-28T12:00:00Z");

    @ParameterizedTest
    @EnumSource(TransactionType.class)
    void personalOwnerIsTheCreatorWithoutAFamily(TransactionType type) {
        var category = Category.personal(id, actor, "  Home  Office\t", type, at);
        assertEquals(new Category(id, PERSONAL, actor, null, "Home  Office", type, actor, at), category);
        assertEquals("Home  Office", category.name());
    }

    @ParameterizedTest
    @EnumSource(TransactionType.class)
    void familyOwnsTheCategoryAndCreatorIsRetained(TransactionType type) {
        var category = Category.family(id, family, actor, "Food", type, at);
        assertEquals(FAMILY, category.scope());
        assertNull(category.userId());
        assertEquals(family, category.familyGroupId());
        assertEquals(actor, category.createdBy());
        assertEquals(type, category.type());
        assertEquals("Category[id=" + id + "]", category.toString());
    }

    @ParameterizedTest
    @EnumSource(FinancialScope.class)
    void rejectsBothOwnersOrNeither(FinancialScope scope) {
        assertThrows(IllegalArgumentException.class,
                () -> new Category(id, scope, actor, family, "Food", EXPENSE, actor, at));
        assertThrows(IllegalArgumentException.class,
                () -> new Category(id, scope, null, null, "Food", EXPENSE, actor, at));
    }

    @Test
    void rejectsWrongOwnerKindAndForeignPersonalCreator() {
        assertThrows(IllegalArgumentException.class,
                () -> new Category(id, PERSONAL, null, family, "Food", EXPENSE, actor, at));
        assertThrows(IllegalArgumentException.class,
                () -> new Category(id, FAMILY, actor, null, "Food", EXPENSE, actor, at));
        assertThrows(IllegalArgumentException.class,
                () -> new Category(id, PERSONAL, UUID.randomUUID(), null, "Food", EXPENSE, actor, at));
    }

    @Test
    void requiresIdentityScopeTypeAuthorAndTime() {
        assertThrows(NullPointerException.class, () -> Category.personal(null, actor, "Pay", INCOME, at));
        assertThrows(NullPointerException.class, () -> new Category(id, null, actor, null, "Pay", INCOME, actor, at));
        assertThrows(NullPointerException.class, () -> Category.personal(id, actor, "Pay", null, at));
        assertThrows(NullPointerException.class, () -> Category.family(id, family, null, "Pay", INCOME, at));
        assertThrows(NullPointerException.class, () -> Category.personal(id, actor, "Pay", INCOME, null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t\n", "\u2003", "A\0B", "A\uD800"})
    void rejectsInvalidNamesOnCreationAndUpdate(String name) {
        assertThrows(IllegalArgumentException.class, () -> Category.personal(id, actor, name, EXPENSE, at));
        var original = Category.family(id, family, actor, "Food", EXPENSE, at);
        assertThrows(IllegalArgumentException.class, () -> original.update(name, EXPENSE, false));
    }

    @Test
    void measuresUnicodeCodePointsAfterTrimming() {
        String symbol = "\uD83C\uDF4E";
        String maximum = symbol.repeat(100);
        assertEquals(symbol, Category.personal(id, actor, " " + symbol, EXPENSE, at).name());
        assertEquals(maximum, Category.family(id, family, actor, "\u2003" + maximum + " ", EXPENSE, at).name());
        assertThrows(IllegalArgumentException.class,
                () -> Category.personal(id, actor, maximum + "x", EXPENSE, at));
    }

    @Test
    void unusedCategoryCanChangeTypeWithoutChangingOwnershipOrHistory() {
        var original = Category.family(id, family, actor, "Food", EXPENSE, at);
        assertEquals(Category.family(id, family, actor, "Salary", INCOME, at),
                original.update(" Salary ", INCOME, false));
        assertEquals("Food", original.name());
        assertEquals(EXPENSE, original.type());
        assertDoesNotThrow(() -> original.requireDeletable(false));
    }

    @Test
    void referencedCategoryAllowsRenameButBlocksTypeChangeAndDeletion() {
        var category = Category.personal(id, actor, "Pay", INCOME, at);
        assertEquals(Category.personal(id, actor, "Salary", INCOME, at), category.update("Salary", INCOME, true));
        assertThrows(IllegalStateException.class, () -> category.update("Food", EXPENSE, true));
        assertThrows(IllegalStateException.class, () -> category.requireDeletable(true));
    }
}
