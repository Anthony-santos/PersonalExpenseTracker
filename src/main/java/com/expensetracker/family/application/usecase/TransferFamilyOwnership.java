package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.domain.FamilyMember;
import com.expensetracker.family.domain.FamilyRole;

import java.util.Objects;
import java.util.UUID;

import static com.expensetracker.family.application.exception.FamilyException.Reason.CONFLICT;

public final class TransferFamilyOwnership implements TransferFamilyOwnershipUseCase {
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;

    public TransferFamilyOwnership(FamilyGroupRepository groups,
                                   FamilyMemberRepository members) {
        this.groups = Objects.requireNonNull(groups);
        this.members = Objects.requireNonNull(members);
    }

    @Override
    public void execute(UUID actor, UUID familyId, UUID target) {
        var owner = FamilyAccess.owner(groups, actor, familyId).member();
        if (actor.equals(target)) {
            throw new FamilyException(CONFLICT);
        }
        var successor = FamilyAccess.activeTarget(members, familyId, target);
        if (successor.role() != FamilyRole.MEMBER) {
            throw new FamilyException(CONFLICT);
        }
        var formerOwner = withRole(owner, FamilyRole.MEMBER);
        var newOwner = withRole(successor, FamilyRole.OWNER);
        FamilyAccess.write(() -> members.transferOwnership(formerOwner, newOwner));
    }

    private static FamilyMember withRole(FamilyMember member, FamilyRole role) {
        return new FamilyMember(member.id(), member.familyGroupId(), member.userId(), role, member.joinedAt(), null);
    }
}
