package com.expensetracker.infrastructure.config;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.application.usecase.AuthorizeFamilyAccessUseCase;

import java.util.Objects;
import java.util.UUID;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;

/** Joins the caller's access check to the family contract without starting a separate transaction. */
final class FamilySavingPotAccessAdapter implements FamilySavingPotAccess {
    private final AuthorizeFamilyAccessUseCase authorization;

    FamilySavingPotAccessAdapter(AuthorizeFamilyAccessUseCase authorization) {
        this.authorization = Objects.requireNonNull(authorization);
    }

    @Override
    public void requireRead(UUID actor, UUID familyId) {
        require(actor, familyId, FamilyPermission.READ);
    }

    @Override
    public void requireWrite(UUID actor, UUID familyId) {
        require(actor, familyId, FamilyPermission.WRITE);
    }

    private void require(UUID actor, UUID familyId, FamilyPermission permission) {
        try {
            Objects.requireNonNull(authorization.execute(actor, familyId, permission));
        } catch (FamilyException denied) {
            throw new SavingPotException(switch (denied.reason()) {
                case NOT_FOUND -> NOT_FOUND;
                case ARCHIVED -> ARCHIVED;
                case INSUFFICIENT_PERMISSION -> INSUFFICIENT_PERMISSION;
                case CONFLICT -> CONFLICT;
                case PERSISTENCE_FAILURE -> PERSISTENCE_FAILURE;
            });
        } catch (RuntimeException failure) {
            throw new SavingPotException(PERSISTENCE_FAILURE);
        }
    }
}
