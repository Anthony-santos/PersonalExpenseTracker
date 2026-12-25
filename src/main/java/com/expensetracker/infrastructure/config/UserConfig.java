package com.expensetracker.infrastructure.config;

import com.expensetracker.user.application.port.PasswordHasher;
import com.expensetracker.user.application.port.UserRepository;
import com.expensetracker.user.application.usecase.GetCurrentUser;
import com.expensetracker.user.application.usecase.GetCurrentUserUseCase;
import com.expensetracker.user.application.usecase.RegisterUser;
import com.expensetracker.user.application.usecase.RegisterUserUseCase;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;

@ApplicationScoped
public class UserConfig {
    @Produces
    Clock clock() {
        return Clock.systemUTC();
    }

    @Produces
    @ApplicationScoped
    GetCurrentUserUseCase currentUser(UserRepository users) {
        return new GetCurrentUser(users);
    }

    @Produces
    @ApplicationScoped
    RegisterUserUseCase registration(UserRepository users, PasswordHasher hasher, Clock clock) {
        var delegate = new RegisterUser(users, hasher, clock);
        return new TransactionalRegisterUser(delegate, QuarkusTransaction.joiningExisting());
    }
}
