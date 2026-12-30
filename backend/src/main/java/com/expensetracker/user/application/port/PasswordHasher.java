package com.expensetracker.user.application.port;

public interface PasswordHasher {
    String hash(String password);
}
