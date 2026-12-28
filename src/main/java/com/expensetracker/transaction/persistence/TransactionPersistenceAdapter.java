package com.expensetracker.transaction.persistence;

import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.shared.application.model.Page;
import com.expensetracker.shared.domain.FinancialScope;
import com.expensetracker.shared.persistence.CategoryConstraints;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.domain.Transaction;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.shared.domain.FinancialScope.*;
import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;

@ApplicationScoped
public class TransactionPersistenceAdapter implements TransactionRepository, CategoryUsageReader {
    private final TransactionPanacheRepository rows;

    public TransactionPersistenceAdapter(TransactionPanacheRepository rows) {
        this.rows = rows;
    }

    @Override
    public Optional<Transaction> findPersonal(UUID actor, UUID id) {
        return find(PERSONAL, actor, id);
    }

    @Override
    public Page<Transaction> listPersonal(UUID actor, TransactionQuery query) {
        return list(PERSONAL, actor, query);
    }

    @Override
    public void insertPersonal(UUID actor, Transaction entry) {
        insert(PERSONAL, actor, entry);
    }

    @Override
    public void updatePersonal(UUID actor, Transaction entry) {
        update(PERSONAL, actor, entry);
    }

    @Override
    public void deletePersonal(UUID actor, UUID id) {
        delete(PERSONAL, actor, id);
    }

    @Override
    public boolean isPersonalReferenced(UUID actor, UUID categoryId) {
        return rows.count(predicate(PERSONAL) + " and categoryId = :category",
                Map.of("owner", actor, "category", categoryId)) > 0;
    }

    @Override
    public Optional<Transaction> findFamily(UUID familyId, UUID id) {
        return find(FAMILY, familyId, id);
    }

    @Override
    public Page<Transaction> listFamily(UUID familyId, TransactionQuery query) {
        return list(FAMILY, familyId, query);
    }

    @Override
    public void insertFamily(UUID familyId, Transaction entry) {
        insert(FAMILY, familyId, entry);
    }

    @Override
    public void updateFamily(UUID familyId, Transaction entry) {
        update(FAMILY, familyId, entry);
    }

    @Override
    public void deleteFamily(UUID familyId, UUID id) {
        delete(FAMILY, familyId, id);
    }

    @Override
    public boolean isFamilyReferenced(UUID familyId, UUID categoryId) {
        return rows.count(predicate(FAMILY) + " and categoryId = :category",
                Map.of("owner", familyId, "category", categoryId)) > 0;
    }

    private static String predicate(FinancialScope scope) {
        return scope == PERSONAL ? "scope = PERSONAL and userId = :owner"
                : "scope = FAMILY and familyGroupId = :owner";
    }

    private Optional<Transaction> find(FinancialScope scope, UUID owner, UUID id) {
        return rows.find(predicate(scope) + " and id = :id", Map.of("owner", owner, "id", id))
                .firstResultOptional().map(TransactionMapper::toDomain);
    }

    private Page<Transaction> list(FinancialScope scope, UUID owner, TransactionQuery query) {
        var where = new StringBuilder(predicate(scope));
        Map<String, Object> params = new HashMap<>();
        params.put("owner", owner);
        if (query.type() != null) {
            where.append(" and type = :type");
            params.put("type", query.type());
        }
        if (query.categoryId() != null) {
            where.append(" and categoryId = :category");
            params.put("category", query.categoryId());
        }
        if (query.dates().startDate() != null) {
            where.append(" and entryDate >= :startDate");
            params.put("startDate", query.dates().startDate());
        }
        if (query.dates().endDate() != null) {
            where.append(" and entryDate <= :endDate");
            params.put("endDate", query.dates().endDate());
        }
        String order = switch (query.sort()) {
            case DATE_DESC -> "entryDate desc";
            case DATE_ASC -> "entryDate asc";
            case AMOUNT_DESC -> "amount desc";
            case AMOUNT_ASC -> "amount asc";
        };
        long total = rows.count(where.toString(), params);
        long offset = (long) query.page() * query.size();
        if (offset >= total) return new Page<>(List.of(), query.page(), query.size(), total);
        // Panache uses an int offset. Never let an oversized page wrap back to earlier rows.
        Math.toIntExact(offset);
        var items = rows.find(where + " order by " + order + ", id asc", params)
                .page(query.page(), query.size()).list().stream().map(TransactionMapper::toDomain).toList();
        return new Page<>(items, query.page(), query.size(), total);
    }

    private static void checkOwner(FinancialScope scope, UUID owner, Transaction entry) {
        if (entry.scope() != scope || !owner.equals(scope == PERSONAL ? entry.userId() : entry.familyGroupId())) {
            throw new TransactionException(NOT_FOUND);
        }
    }

    private void insert(FinancialScope scope, UUID owner, Transaction entry) {
        checkOwner(scope, owner, entry);
        write(() -> rows.persistAndFlush(TransactionMapper.toEntity(entry)));
    }

    private void update(FinancialScope scope, UUID owner, Transaction entry) {
        checkOwner(scope, owner, entry);
        write(() -> requireOne(rows.update("""
                set categoryId = :category, description = :description, amount = :amount,
                    type = :type, entryDate = :entryDate, updatedAt = :updatedAt
                where """ + " " + predicate(scope) + " and id = :id and createdBy = :author",
                Map.of("category", entry.categoryId(), "description", entry.description(),
                        "amount", entry.amount().value(), "type", entry.type(), "entryDate", entry.date(),
                        "updatedAt", entry.updatedAt(), "owner", owner, "id", entry.id(), "author", entry.createdBy()))));
    }

    private void delete(FinancialScope scope, UUID owner, UUID id) {
        write(() -> requireOne(rows.delete(predicate(scope) + " and id = :id", Map.of("owner", owner, "id", id))));
    }

    private static void requireOne(long affected) {
        if (affected != 1) throw new TransactionException(NOT_FOUND);
    }

    private static void write(Runnable operation) {
        try {
            operation.run();
        } catch (TransactionException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            throw new TransactionException(CategoryConstraints.classify(failure) == CategoryConstraints.REFERENCE
                    ? CONFLICT : PERSISTENCE_FAILURE);
        }
    }
}
