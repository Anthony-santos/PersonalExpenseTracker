package com.expensetracker.savingpot.application.port;

import com.expensetracker.savingpot.application.model.SavingPotResult;
import com.expensetracker.savingpot.domain.SavingPot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavingPotRepository {
    Optional<SavingPotResult> find(UUID familyId, UUID potId);

    /** Include archived pots belonging to this family. */
    List<SavingPotResult> list(UUID familyId);

    /** Check all statuses except the candidate ID. Translate concurrent uniqueness violations to DUPLICATE_NAME. */
    boolean existsOther(UUID familyId, String normalizedName, UUID candidateId);

    /** Store the pot and any opening movement atomically and return the persisted version. */
    long insert(SavingPot.Opening opening);

    /** Match the family, pot ID, active state and expected version. Return the persisted version or reject stale writes. */
    long update(SavingPot pot, long expectedVersion);
}
