package com.expensetracker.family.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FamilyGroupTest {
    private final UUID id = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();
    private final Instant start = Instant.EPOCH;
    private final Instant later = start.plusSeconds(60);
    private final FamilyGroup group = FamilyGroup.create(id, "Home", user, start);

    @Test
    void creatorStartsAsOwnerAtCreation() {
        var membership = UUID.randomUUID();
        assertEquals(FamilyGroupStatus.ACTIVE, group.status());
        assertEquals(start, group.updatedAt());
        assertEquals(new FamilyMember(membership, id, user, FamilyRole.OWNER, start, null),
                group.initialOwner(membership));
    }

    @Test
    void requiresIdentityAuthorTimesAndStatus() {
        assertThrows(NullPointerException.class, () -> FamilyGroup.create(null, "Home", user, start));
        assertThrows(NullPointerException.class, () -> FamilyGroup.create(id, "Home", null, start));
        assertThrows(NullPointerException.class, () -> FamilyGroup.create(id, "Home", user, null));
        assertThrows(NullPointerException.class, () -> new FamilyGroup(id, "Home", user, start, null, group.status()));
        assertThrows(NullPointerException.class, () -> new FamilyGroup(id, "Home", user, start, start, null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", "\u2003", "a\0b", "\uD800"})
    void validatesNamesAtCreationAndRename(String name) {
        assertThrows(IllegalArgumentException.class, () -> FamilyGroup.create(id, name, user, start));
        assertThrows(IllegalArgumentException.class, () -> group.rename(name, later));
    }

    @Test
    void preservesOriginalCreatorAndHistoryAcrossChanges() {
        var renamed = group.rename("House", later);
        var archived = renamed.archive(later.plusSeconds(1));
        assertEquals("Home", group.name());
        assertEquals(FamilyGroupStatus.ACTIVE, renamed.status());
        assertEquals(later, renamed.updatedAt());
        assertEquals(new FamilyGroup(id, "House", user, start, later.plusSeconds(1),
                FamilyGroupStatus.ARCHIVED), archived);
        assertThrows(IllegalStateException.class, () -> archived.rename("Other", later));
        assertThrows(IllegalStateException.class, () -> archived.archive(later));
        assertThrows(IllegalStateException.class, () -> archived.initialOwner(UUID.randomUUID()));
    }

    @Test
    void changesCannotMoveTimeBackwards() {
        assertThrows(IllegalArgumentException.class, () -> group.archive(start.minusSeconds(1)));
        var renamed = group.rename("New", later);
        assertThrows(IllegalArgumentException.class, () -> renamed.rename("Old", start));
    }
}
