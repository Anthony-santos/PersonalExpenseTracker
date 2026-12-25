package com.expensetracker.infrastructure.config;

import com.expensetracker.user.application.PasswordHasher;
import com.expensetracker.user.application.RegisterUser;
import com.expensetracker.user.application.RegisterUserUseCase;
import com.expensetracker.user.application.UserRepository;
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
