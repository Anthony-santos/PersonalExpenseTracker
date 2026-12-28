package com.expensetracker.category.persistence;

import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.domain.Category;
import com.expensetracker.transaction.domain.Transaction.CategoryReference;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.*;
import static com.expensetracker.shared.domain.TransactionType.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OwnedCategoryReaderAdapterTest {
    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final OwnedCategoryReaderAdapter reader = new OwnedCategoryReaderAdapter(categories);
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();

    @Test
    void personalLookupReturnsOnlyCategoryFacts() {
        when(categories.findPersonal(actor, id)).thenReturn(Optional.of(
                Category.personal(id, actor, "Pay", INCOME, Instant.EPOCH)));
        assertEquals(new CategoryReference(id, PERSONAL, actor, INCOME), reader.findPersonal(actor, id).orElseThrow());
        assertTrue(reader.findPersonal(UUID.randomUUID(), id).isEmpty());
    }

    @Test
    void familyLookupUsesGroupAsOwnerRegardlessOfCreator() {
        when(categories.findFamily(family, id)).thenReturn(Optional.of(
                Category.family(id, family, actor, "Food", EXPENSE, Instant.EPOCH)));
        assertEquals(new CategoryReference(id, FAMILY, family, EXPENSE), reader.findFamily(family, id).orElseThrow());
        assertTrue(reader.findFamily(UUID.randomUUID(), id).isEmpty());
    }
}
