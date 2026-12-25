package com.expensetracker.user.application.usecase;

import com.expensetracker.user.application.model.GetCurrentUserResult;

import java.util.UUID;

public interface GetCurrentUserUseCase {
    GetCurrentUserResult execute(UUID userId);
}
