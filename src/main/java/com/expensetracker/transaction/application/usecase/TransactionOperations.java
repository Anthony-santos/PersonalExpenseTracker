package com.expensetracker.transaction.application.usecase;

import com.expensetracker.shared.application.model.Page;
import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.model.TransactionQuery;
import com.expensetracker.transaction.domain.Transaction;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.expensetracker.transaction.application.exception.TransactionException.Reason.PERSISTENCE_FAILURE;

final class TransactionOperations {
    private TransactionOperations() {}

    static <T> Page<T> page(Page<Transaction> result, TransactionQuery query,
                            Predicate<Transaction> owned, Function<Transaction, T> mapper) {
        // Never return a partial page or a count from a mismatched query.
        if (result.page() != query.page() || result.size() != query.size()
                || result.items().stream().anyMatch(entry ->
                        !owned.test(entry) || !query.matches(entry))) {
            throw new TransactionException(PERSISTENCE_FAILURE);
        }
        for (int i = 1; i < result.items().size(); i++) {
            if (query.sort().compare(result.items().get(i - 1), result.items().get(i)) >= 0) {
                throw new TransactionException(PERSISTENCE_FAILURE);
            }
        }
        return new Page<>(result.items().stream().map(mapper).toList(),
                result.page(), result.size(), result.totalElements());
    }

    static <T> T query(Supplier<T> operation) {
        try {
            return Objects.requireNonNull(operation.get());
        } catch (TransactionException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            throw new TransactionException(PERSISTENCE_FAILURE);
        }
    }

    static void run(Runnable operation) {
        query(() -> {
            operation.run();
            return true;
        });
    }
}
