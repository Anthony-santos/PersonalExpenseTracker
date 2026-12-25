package com.expensetracker.infrastructure.config;

import com.expensetracker.user.application.exception.DuplicateEmailException;
import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.model.RegisterUserResult;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
import io.quarkus.narayana.jta.TransactionRunner;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionalRegisterUserTest {
    private final RegisterUserCommand command = new RegisterUserCommand("Ada", "ada@example.org", "synthetic-test");
    private final RegisterUserUseCase delegate = mock(RegisterUserUseCase.class);
    private final TransactionRunner transaction = mock(TransactionRunner.class);
    private final TransactionalRegisterUser registration = new TransactionalRegisterUser(delegate, transaction);

    @Test
    void letsDelegateFailureEscapeTheTransactionForRollback() {
        var failure = new DuplicateEmailException();
        when(delegate.execute(command)).thenThrow(failure);
        when(transaction.<RegisterUserResult>call(any())).thenAnswer(invocation -> {
            Callable<RegisterUserResult> work = invocation.getArgument(0);
            assertSame(failure, assertThrows(DuplicateEmailException.class, work::call));
            throw failure;
        });
        assertSame(failure, assertThrows(DuplicateEmailException.class, () -> registration.execute(command)));
        verify(delegate).execute(command);
    }

    @Test
    void translatesConflictAfterDelegateReturns() {
        var violation = new ConstraintViolationException("insert", new SQLException("detail", "23505"),
                "users_email_unique");
        when(transaction.<RegisterUserResult>call(any())).thenAnswer(invocation -> {
            Callable<RegisterUserResult> work = invocation.getArgument(0);
            work.call();
            throw new IllegalStateException(violation);
        });
        var error = assertThrows(DuplicateEmailException.class, () -> registration.execute(command));
        assertNull(error.getCause());
        verify(delegate).execute(command);
    }

    @Test
    void preservesUnrelatedCommitFailures() {
        var failure = new ConstraintViolationException("insert", new SQLException("detail", "23505"), "users_pkey");
        when(transaction.call(any())).thenThrow(failure);
        assertSame(failure, assertThrows(ConstraintViolationException.class, () -> registration.execute(command)));
    }
}
