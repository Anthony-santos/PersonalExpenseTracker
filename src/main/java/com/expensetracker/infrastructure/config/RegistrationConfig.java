package com.expensetracker.infrastructure.config;

import com.expensetracker.user.application.port.PasswordHasher;
import com.expensetracker.user.application.port.UserRepository;
import com.expensetracker.user.application.usecase.RegisterUser;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;

@ApplicationScoped
public class RegistrationConfig {
    @Produces
    @ApplicationScoped
    RegisterUserUseCase registration(UserRepository users, PasswordHasher hasher) {
        var delegate = new RegisterUser(users, hasher, Clock.systemUTC());
        return new TransactionalRegisterUser(delegate, QuarkusTransaction.joiningExisting());
    }
}
