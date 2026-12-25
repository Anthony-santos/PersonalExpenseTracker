package com.expensetracker.auth.application.port;

public interface PasswordVerifier {
    /** Return false for a mismatch. Verification failures must propagate. */
    boolean matches(String password, String passwordHash);

    /** Supply a precomputed, valid hash with the same work factor as real accounts. */
    String dummyHash();
}
