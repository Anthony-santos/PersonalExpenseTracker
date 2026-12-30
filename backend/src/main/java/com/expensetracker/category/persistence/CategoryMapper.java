package com.expensetracker.category.persistence;

import com.expensetracker.category.domain.Category;

final class CategoryMapper {
    private CategoryMapper() {}

    static CategoryJpaEntity toEntity(Category category) {
        var row = new CategoryJpaEntity();
        row.id = category.id();
        row.scope = category.scope();
        row.userId = category.userId();
        row.familyGroupId = category.familyGroupId();
        row.name = category.name();
        row.type = category.type();
        row.createdBy = category.createdBy();
        row.createdAt = category.createdAt();
        return row;
    }

    static Category toDomain(CategoryJpaEntity row) {
        return new Category(row.id, row.scope, row.userId, row.familyGroupId,
                row.name, row.type, row.createdBy, row.createdAt);
    }
}
