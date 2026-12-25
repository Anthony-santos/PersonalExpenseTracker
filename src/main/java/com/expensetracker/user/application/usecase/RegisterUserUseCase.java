package com.expensetracker.user.application.usecase;

import com.expensetracker.user.application.model.RegisterUserCommand;
import com.expensetracker.user.application.model.RegisterUserResult;

public interface RegisterUserUseCase {
    RegisterUserResult execute(RegisterUserCommand command);
}
