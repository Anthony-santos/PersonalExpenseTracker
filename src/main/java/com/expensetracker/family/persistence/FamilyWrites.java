package com.expensetracker.family.persistence;

import com.expensetracker.family.application.exception.FamilyException;
import org.postgresql.util.PSQLException;

import java.util.Set;

public final class FamilyWrites {
    private static final Set<String> UNIQUE = Set.of("family_active_member", "family_active_owner",
            "family_pending_invitation");

    private FamilyWrites() {}

    static void requireOne(int updated) {
        if (updated != 1) {
            throw new FamilyException(FamilyException.Reason.CONFLICT);
        }
    }

    public static boolean isConflict(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof PSQLException sql && sql.getServerErrorMessage() != null) {
                String name = sql.getServerErrorMessage().getConstraint();
                if (name != null && (("23505".equals(sql.getSQLState()) && UNIQUE.contains(name))
                        || ("23514".equals(sql.getSQLState()) && "family_requires_owner".equals(name)))) {
                    return true;
                }
            }
        }
        return false;
    }
}
