package com.expensetracker.user.application;

public interface PasswordHasher {
    String hash(String password);
}
