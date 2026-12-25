package com.expensetracker.user.application;

public interface RegisterUserUseCase {
    RegisterUserResult execute(RegisterUserCommand command);
}
