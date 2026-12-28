package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.model.FamilyMembership;
import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyGroupStatus;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;

import static com.expensetracker.family.application.exception.FamilyException.Reason.*;

final class FamilyAccess {
    private FamilyAccess() {}

    static void requireActor(UUID actor) {
        if (actor == null) {
            throw new IllegalArgumentException("Acting user is required");
        }
    }

    static FamilyMembership current(FamilyGroupRepository groups, UUID actor, UUID familyId) {
        return authorize(groups, actor, familyId, FamilyPermission.READ);
    }

    static FamilyMembership authorize(FamilyGroupRepository groups, UUID actor, UUID familyId,
                                      FamilyPermission permission) {
        requireActor(actor);
        if (familyId == null || permission == null) {
            throw new IllegalArgumentException("Family ID and permission are required");
        }
        var current = query(() -> groups.findForMember(actor, familyId))
                .filter(row -> row.group().id().equals(familyId) && row.isCurrentFor(actor))
                .orElseThrow(() -> new FamilyException(NOT_FOUND));
        if (permission == FamilyPermission.ADMINISTER && current.member().role() != FamilyRole.OWNER) {
            throw new FamilyException(INSUFFICIENT_PERMISSION);
        }
        if (permission != FamilyPermission.READ && current.group().status() == FamilyGroupStatus.ARCHIVED) {
            throw new FamilyException(ARCHIVED);
        }
        return current;
    }

    static FamilyGroup writableByOwner(FamilyGroupRepository groups, UUID actor, UUID familyId) {
        return owner(groups, actor, familyId).group();
    }

    static FamilyMembership owner(FamilyGroupRepository groups, UUID actor, UUID familyId) {
        return authorize(groups, actor, familyId, FamilyPermission.ADMINISTER);
    }

    static void requireTarget(UUID target) {
        if (target == null) {
            throw new IllegalArgumentException("Target user is required");
        }
    }

    static FamilyMember activeTarget(FamilyMemberRepository members, UUID familyId, UUID target) {
        requireTarget(target);
        return query(() -> members.findActive(familyId, target))
                .filter(member -> member.isActive() && member.familyGroupId().equals(familyId)
                        && member.userId().equals(target))
                .orElseThrow(() -> new FamilyException(NOT_FOUND));
    }

    static void endMembership(FamilyMemberRepository members, FamilyGroup family, FamilyMember member, Clock clock) {
        Instant now = changeTime(family, clock);
        if (member.role() == FamilyRole.OWNER || now.isBefore(member.joinedAt())) {
            throw new FamilyException(CONFLICT);
        }
        var ended = member.leave(family, now);
        write(() -> members.update(ended));
    }

    static Instant changeTime(FamilyGroup group, Clock clock) {
        Instant now = clock.instant();
        if (now.isBefore(group.updatedAt())) {
            throw new FamilyException(CONFLICT);
        }
        return now;
    }

    static <T> T query(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (FamilyException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            // Persistence diagnostics may contain bound values.
            throw new FamilyException(PERSISTENCE_FAILURE);
        }
    }

    static void write(Runnable operation) {
        query(() -> {
            operation.run();
            return null;
        });
    }
}
