package com.expensetracker.auth.security;

import com.expensetracker.user.application.PasswordHasher;
import com.expensetracker.user.application.RegistrationPasswordPolicy;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class BCryptPasswordHasher implements PasswordHasher {
    @Override
    public String hash(String password) {
        RegistrationPasswordPolicy.validate(password);
        return BcryptUtil.bcryptHash(password, 12);
    }
}
