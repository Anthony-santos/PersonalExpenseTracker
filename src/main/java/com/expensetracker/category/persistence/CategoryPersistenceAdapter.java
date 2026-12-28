package com.expensetracker.category.persistence;

import com.expensetracker.category.application.exception.CategoryException;
import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.domain.Category;
import com.expensetracker.shared.domain.TransactionType;
import jakarta.enterprise.context.ApplicationScoped;
import org.hibernate.exception.ConstraintViolationException;
import org.postgresql.util.PSQLException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.expensetracker.category.application.exception.CategoryException.Reason.*;
import static com.expensetracker.shared.domain.FinancialScope.*;

@ApplicationScoped
public class CategoryPersistenceAdapter implements CategoryRepository {
    private static final String PRIVATE_OWNER = "scope = PERSONAL and userId = ?1";
    private static final String FAMILY_OWNER = "scope = FAMILY and familyGroupId = ?1";
    private static final String BY_ID = " and id = ?2";
    private static final String OTHER = " and type = ?2 and lower(trim(name)) = ?3 and id <> ?4";

    private final CategoryPanacheRepository rows;

    public CategoryPersistenceAdapter(CategoryPanacheRepository rows) {
        this.rows = rows;
    }

    @Override
    public Optional<Category> findPersonal(UUID actor, UUID id) {
        return rows.find(PRIVATE_OWNER + BY_ID, actor, id).firstResultOptional().map(CategoryMapper::toDomain);
    }

    @Override
    public List<Category> listPersonal(UUID actor, TransactionType type) {
        return list(PRIVATE_OWNER, actor, type);
    }

    @Override
    public boolean existsOtherPersonal(UUID actor, TransactionType type, String normalizedName, UUID candidateId) {
        return rows.count(PRIVATE_OWNER + OTHER, actor, type, normalizedName, candidateId) > 0;
    }

    @Override
    public void insertPersonal(Category category) {
        if (category.scope() != PERSONAL) throw new CategoryException(NOT_FOUND);
        write(() -> rows.persistAndFlush(CategoryMapper.toEntity(category)));
    }

    @Override
    public void updatePersonal(Category category) {
        if (category.scope() != PERSONAL) throw new CategoryException(NOT_FOUND);
        update(PRIVATE_OWNER, category.userId(), category);
    }

    @Override
    public void deletePersonal(UUID actor, UUID id) {
        write(() -> requireOne(rows.delete(PRIVATE_OWNER + BY_ID, actor, id)));
    }

    @Override
    public Optional<Category> findFamily(UUID familyId, UUID id) {
        return rows.find(FAMILY_OWNER + BY_ID, familyId, id).firstResultOptional().map(CategoryMapper::toDomain);
    }

    @Override
    public List<Category> listFamily(UUID familyId, TransactionType type) {
        return list(FAMILY_OWNER, familyId, type);
    }

    @Override
    public boolean existsOtherFamily(UUID familyId, TransactionType type, String normalizedName, UUID candidateId) {
        return rows.count(FAMILY_OWNER + OTHER, familyId, type, normalizedName, candidateId) > 0;
    }

    @Override
    public void insertFamily(Category category) {
        if (category.scope() != FAMILY) throw new CategoryException(NOT_FOUND);
        write(() -> rows.persistAndFlush(CategoryMapper.toEntity(category)));
    }

    @Override
    public void updateFamily(Category category) {
        if (category.scope() != FAMILY) throw new CategoryException(NOT_FOUND);
        update(FAMILY_OWNER, category.familyGroupId(), category);
    }

    @Override
    public void deleteFamily(UUID familyId, UUID id) {
        write(() -> requireOne(rows.delete(FAMILY_OWNER + BY_ID, familyId, id)));
    }

    private List<Category> list(String predicate, UUID owner, TransactionType type) {
        var result = type == null
                ? rows.list(predicate + " order by id", owner)
                : rows.list(predicate + " and type = ?2 order by id", owner, type);
        return result.stream().map(CategoryMapper::toDomain).toList();
    }

    private void update(String predicate, UUID owner, Category category) {
        write(() -> requireOne(rows.update("set name = ?3, type = ?4 where " + predicate + BY_ID,
                owner, category.id(), category.name(), category.type())));
    }

    private static void requireOne(long affected) {
        if (affected == 0) throw new CategoryException(NOT_FOUND);
    }

    private static void write(Runnable operation) {
        try {
            operation.run();
        } catch (CategoryException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            throw new CategoryException(duplicateName(failure) ? DUPLICATE_NAME : PERSISTENCE_FAILURE);
        }
    }

    private static boolean duplicateName(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && nameConflict(violation.getSQLState(), violation.getConstraintName())) return true;
            if (cause instanceof PSQLException postgres && postgres.getServerErrorMessage() != null
                    && nameConflict(postgres.getSQLState(), postgres.getServerErrorMessage().getConstraint())) return true;
        }
        return false;
    }

    private static boolean nameConflict(String state, String constraint) {
        return "23505".equals(state) && ("categories_personal_name_uq".equals(constraint)
                || "categories_family_name_uq".equals(constraint));
    }
}
