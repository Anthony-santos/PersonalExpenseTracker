package com.expensetracker.transaction.persistence;

import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.shared.domain.Money;
import com.expensetracker.transaction.domain.Transaction;

final class TransactionMapper {
    private TransactionMapper() {}

    static TransactionJpaEntity toEntity(Transaction entry) {
        var row = new TransactionJpaEntity();
        row.id = entry.id();
        row.scope = entry.scope();
        row.userId = entry.userId();
        row.familyGroupId = entry.familyGroupId();
        row.categoryId = entry.categoryId();
        row.description = entry.description();
        row.amount = entry.amount().value();
        row.type = entry.type();
        row.entryDate = entry.date();
        row.createdBy = entry.createdBy();
        row.createdAt = entry.createdAt();
        row.updatedAt = entry.updatedAt();
        return row;
    }

    static Transaction toDomain(TransactionJpaEntity row) {
        // The applicable composite foreign key guarantees these category facts.
        var owner = row.scope == FinancialScope.PERSONAL ? row.userId : row.familyGroupId;
        var category = new Transaction.CategoryReference(row.categoryId, row.scope, owner, row.type);
        return new Transaction(row.id, row.scope, row.userId, row.familyGroupId, category, row.description,
                new Money(row.amount), row.type, row.entryDate, row.createdBy, row.createdAt, row.updatedAt);
    }
}
