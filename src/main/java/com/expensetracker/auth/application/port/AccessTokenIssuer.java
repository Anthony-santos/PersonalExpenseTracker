package com.expensetracker.auth.application.port;

import com.expensetracker.auth.application.model.IssuedAccessToken;

import java.util.UUID;

public interface AccessTokenIssuer {
    IssuedAccessToken issue(UUID userId);
}
