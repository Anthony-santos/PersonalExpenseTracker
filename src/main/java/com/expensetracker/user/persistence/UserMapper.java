package com.expensetracker.user.persistence;

import com.expensetracker.user.domain.Email;
import com.expensetracker.user.domain.User;

final class UserMapper {
    private UserMapper() {
    }

    static UserJpaEntity toEntity(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.id = user.id();
        entity.name = user.name();
        entity.email = user.email().value();
        entity.passwordHash = user.passwordHash();
        entity.createdAt = user.createdAt();
        return entity;
    }

    static User toDomain(UserJpaEntity entity) {
        return new User(entity.id, entity.name, new Email(entity.email), entity.passwordHash, entity.createdAt);
    }
}
