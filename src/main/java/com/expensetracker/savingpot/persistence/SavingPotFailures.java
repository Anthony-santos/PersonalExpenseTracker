package com.expensetracker.savingpot.persistence;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import jakarta.persistence.OptimisticLockException;
import org.hibernate.StaleStateException;
import org.hibernate.exception.ConstraintViolationException;
import org.postgresql.util.PSQLException;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;

public final class SavingPotFailures {
    private SavingPotFailures() {}

    public static SavingPotException translate(Throwable failure) {
        for (var cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SavingPotException known) return known;
            if (cause instanceof OptimisticLockException || cause instanceof StaleStateException) {
                return new SavingPotException(STALE_VERSION);
            }
            if (cause instanceof ConstraintViolationException violation
                    && duplicate(violation.getSQLState(), violation.getConstraintName())) {
                return new SavingPotException(DUPLICATE_NAME);
            }
            if (cause instanceof PSQLException sql && sql.getServerErrorMessage() != null
                    && duplicate(sql.getSQLState(), sql.getServerErrorMessage().getConstraint())) {
                return new SavingPotException(DUPLICATE_NAME);
            }
        }
        return new SavingPotException(PERSISTENCE_FAILURE);
    }

    private static boolean duplicate(String state, String name) {
        return "23505".equals(state) && "saving_pots_family_name_uq".equals(name);
    }
}
