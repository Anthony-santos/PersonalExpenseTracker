package com.expensetracker.infrastructure.config;

import com.expensetracker.auth.application.port.AccessTokenIssuer;
import com.expensetracker.auth.application.port.PasswordVerifier;
import com.expensetracker.auth.application.port.UserCredentialsReader;
import com.expensetracker.auth.application.usecase.Login;
import com.expensetracker.auth.application.usecase.LoginUseCase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class LoginConfig {
    @Produces
    @ApplicationScoped
    LoginUseCase login(UserCredentialsReader reader, PasswordVerifier verifier, AccessTokenIssuer issuer) {
        return new Login(reader, verifier, issuer);
    }
}
