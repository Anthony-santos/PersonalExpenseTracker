package com.expensetracker.infrastructure.config;

import com.expensetracker.user.application.exception.DuplicateEmailException;
import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.model.RegisterUserResult;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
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
