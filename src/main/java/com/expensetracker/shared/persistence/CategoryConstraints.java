package com.expensetracker.shared.persistence;

import org.hibernate.exception.ConstraintViolationException;
import org.postgresql.util.PSQLException;

/** Classify only named V3 and V4 constraints, never SQL messages or bound values. */
public enum CategoryConstraints {
    NAME, REFERENCE, OTHER;

    public static CategoryConstraints classify(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            CategoryConstraints match = OTHER;
            if (cause instanceof ConstraintViolationException violation) {
                match = classify(violation.getSQLState(), violation.getConstraintName());
            } else if (cause instanceof PSQLException postgres && postgres.getServerErrorMessage() != null) {
                match = classify(postgres.getSQLState(), postgres.getServerErrorMessage().getConstraint());
            }
            if (match != OTHER) return match;
        }
        return OTHER;
    }

    private static CategoryConstraints classify(String state, String name) {
        if ("23505".equals(state) && ("categories_personal_name_uq".equals(name)
                || "categories_family_name_uq".equals(name))) return NAME;
        if ("23503".equals(state) && ("transactions_personal_category_fk".equals(name)
                || "transactions_family_category_fk".equals(name))) return REFERENCE;
        return OTHER;
    }
}
