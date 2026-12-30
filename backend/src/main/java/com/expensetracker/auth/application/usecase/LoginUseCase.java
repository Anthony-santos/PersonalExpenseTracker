package com.expensetracker.auth.application.usecase;

import com.expensetracker.auth.application.model.LoginCommand;
import com.expensetracker.auth.application.model.LoginResult;

public interface LoginUseCase {
    LoginResult execute(LoginCommand command);
}
