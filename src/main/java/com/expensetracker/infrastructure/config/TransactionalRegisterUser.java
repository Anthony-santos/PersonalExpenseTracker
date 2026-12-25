package com.expensetracker.infrastructure.config;

import com.expensetracker.user.application.DuplicateEmailException;
import com.expensetracker.user.application.RegisterUserCommand;
import com.expensetracker.user.application.RegisterUserResult;
import com.expensetracker.user.application.RegisterUserUseCase;
import com.expensetracker.user.persistence.UserPersistenceAdapter;
import io.quarkus.narayana.jta.TransactionRunner;

record TransactionalRegisterUser(RegisterUserUseCase delegate, TransactionRunner transaction)
        implements RegisterUserUseCase {
    @Override
    public RegisterUserResult execute(RegisterUserCommand command) {
        try {
            return transaction.call(() -> delegate.execute(command));
        } catch (RuntimeException failure) {
            if (UserPersistenceAdapter.isDuplicateEmail(failure)) {
                throw new DuplicateEmailException();
            }
            throw failure;
        }
    }
}
