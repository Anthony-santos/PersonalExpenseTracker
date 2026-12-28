package com.expensetracker.savingpot.application.usecase;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.domain.SavingPot;
import com.expensetracker.savingpot.domain.SavingPotStatus;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import static com.expensetracker.savingpot.application.exception.SavingPotException.Reason.*;

final class SavingPots {
    private SavingPots() {}

    static void requireContext(UUID actor, UUID familyId) {
        if (actor == null || familyId == null) throw new IllegalArgumentException("Actor and family are required");
    }

    static SavingPotResult find(SavingPotRepository pots, UUID familyId, UUID potId) {
        if (potId == null) throw new IllegalArgumentException("Pot ID is required");
        return call(() -> pots.find(familyId, potId))
                .filter(row -> familyId.equals(row.pot().familyGroupId()) && potId.equals(row.pot().id()))
                .orElseThrow(() -> new SavingPotException(NOT_FOUND));
    }

    static SavingPot writable(FamilySavingPotAccess access, SavingPotRepository pots,
                              UUID actor, UUID familyId, UUID potId, long version) {
        requireContext(actor, familyId);
        access.requireWrite(actor, familyId);
        if (version < 0) throw new IllegalArgumentException("Invalid version");
        var current = find(pots, familyId, potId);
        if (current.pot().status() == SavingPotStatus.ARCHIVED) throw new SavingPotException(ARCHIVED);
        if (current.version() != version) throw new SavingPotException(STALE_VERSION);
        return current.pot();
    }

    static void requireUnique(SavingPotRepository pots, SavingPot candidate) {
        String key = candidate.name().toLowerCase(Locale.ROOT);
        if (call(() -> pots.existsOther(candidate.familyGroupId(), key, candidate.id()))) {
            throw new SavingPotException(DUPLICATE_NAME);
        }
    }

    static <T> T call(Supplier<T> operation) {
        try {
            return Objects.requireNonNull(operation.get());
        } catch (SavingPotException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            throw new SavingPotException(PERSISTENCE_FAILURE);
        }
    }
}
