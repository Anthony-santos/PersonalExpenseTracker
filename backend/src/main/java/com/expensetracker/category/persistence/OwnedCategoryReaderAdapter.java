package com.expensetracker.category.persistence;

import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.domain.Transaction.CategoryReference;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class OwnedCategoryReaderAdapter implements OwnedCategoryReader {
    private final CategoryRepository categories;

    public OwnedCategoryReaderAdapter(CategoryRepository categories) {
        this.categories = categories;
    }

    @Override
    public Optional<CategoryReference> findPersonal(UUID actor, UUID categoryId) {
        return categories.findPersonal(actor, categoryId)
                .map(c -> new CategoryReference(c.id(), c.scope(), c.userId(), c.type()));
    }

    @Override
    public Optional<CategoryReference> findFamily(UUID familyId, UUID categoryId) {
        return categories.findFamily(familyId, categoryId)
                .map(c -> new CategoryReference(c.id(), c.scope(), c.familyGroupId(), c.type()));
    }
}
