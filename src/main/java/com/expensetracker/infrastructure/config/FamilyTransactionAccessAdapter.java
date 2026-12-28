package com.expensetracker.infrastructure.config;

import com.expensetracker.transaction.application.exception.TransactionException;
import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.application.usecase.AuthorizeFamilyAccessUseCase;

import java.util.Objects;
import java.util.UUID;

import static com.expensetracker.transaction.application.exception.TransactionException.Reason.*;

/** Joins the caller's access check to the family contract without starting a separate transaction. */
final class FamilyTransactionAccessAdapter implements FamilyTransactionAccess {
    private final AuthorizeFamilyAccessUseCase authorization;

    FamilyTransactionAccessAdapter(AuthorizeFamilyAccessUseCase authorization) {
        this.authorization = Objects.requireNonNull(authorization);
    }

    @Override
    public void requireRead(UUID actor, UUID familyId) {
        require(actor, familyId, FamilyPermission.READ);
    }

    @Override
    public Role requireWrite(UUID actor, UUID familyId) {
        return require(actor, familyId, FamilyPermission.WRITE);
    }

    private Role require(UUID actor, UUID familyId, FamilyPermission permission) {
        try {
            return switch (authorization.execute(actor, familyId, permission)) {
                case OWNER -> Role.OWNER;
                case MEMBER -> Role.MEMBER;
            };
        } catch (FamilyException denied) {
            throw new TransactionException(switch (denied.reason()) {
                case NOT_FOUND -> NOT_FOUND;
                case ARCHIVED -> ARCHIVED;
                case INSUFFICIENT_PERMISSION -> INSUFFICIENT_PERMISSION;
                case CONFLICT -> CONFLICT;
                case PERSISTENCE_FAILURE -> PERSISTENCE_FAILURE;
            });
        } catch (RuntimeException failure) {
            throw new TransactionException(PERSISTENCE_FAILURE);
        }
    }
}
