package com.expensetracker.infrastructure.config;

import com.expensetracker.family.application.exception.FamilyException;
import com.expensetracker.family.application.port.FamilyGroupRepository;
import com.expensetracker.family.application.port.FamilyInvitationRepository;
import com.expensetracker.family.application.port.FamilyMemberRepository;
import com.expensetracker.family.application.port.RegisteredUserReader;
import com.expensetracker.family.application.usecase.*;
import com.expensetracker.family.persistence.FamilyWrites;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;
import java.util.concurrent.Callable;

@ApplicationScoped
public class FamilyConfig {
    private final FamilyGroupRepository groups;
    private final FamilyMemberRepository members;
    private final FamilyInvitationRepository invitations;
    private final RegisteredUserReader users;
    private final Clock clock;

    public FamilyConfig(FamilyGroupRepository groups, FamilyMemberRepository members,
                        FamilyInvitationRepository invitations, RegisteredUserReader users, Clock clock) {
        this.groups = groups;
        this.members = members;
        this.invitations = invitations;
        this.users = users;
        this.clock = clock;
    }

    @Produces
    @ApplicationScoped
    AuthorizeFamilyAccessUseCase authorizeFamilyAccess() {
        // The caller owns the transaction so the family lock spans the protected operation.
        return new AuthorizeFamilyAccess(groups);
    }

    @Produces
    @ApplicationScoped
    CreateFamilyGroupUseCase createFamilyGroup() {
        var delegate = new CreateFamilyGroup(groups, members, clock);
        return (actor, name) -> call(() -> delegate.execute(actor, name));
    }

    @Produces
    @ApplicationScoped
    ListFamilyGroupsUseCase listFamilyGroups() {
        var delegate = new ListFamilyGroups(groups);
        return (actor) -> call(() -> delegate.execute(actor));
    }

    @Produces
    @ApplicationScoped
    GetFamilyGroupUseCase getFamilyGroup() {
        var delegate = new GetFamilyGroup(groups);
        return (actor, familyId) -> call(() -> delegate.execute(actor, familyId));
    }

    @Produces
    @ApplicationScoped
    UpdateFamilyGroupUseCase updateFamilyGroup() {
        var delegate = new UpdateFamilyGroup(groups, clock);
        return (actor, familyId, name) -> call(() -> delegate.execute(actor, familyId, name));
    }

    @Produces
    @ApplicationScoped
    ArchiveFamilyGroupUseCase archiveFamilyGroup() {
        var delegate = new ArchiveFamilyGroup(groups, invitations, clock);
        return (actor, familyId) -> run(() -> delegate.execute(actor, familyId));
    }

    @Produces
    @ApplicationScoped
    InviteFamilyMemberUseCase inviteFamilyMember() {
        var delegate = new InviteFamilyMember(groups, members, invitations, users, clock);
        return (actor, familyId, invitee) -> call(() -> delegate.execute(actor, familyId, invitee));
    }

    @Produces
    @ApplicationScoped
    ListReceivedInvitationsUseCase listReceivedInvitations() {
        var delegate = new ListReceivedInvitations(invitations);
        return (actor) -> call(() -> delegate.execute(actor));
    }

    @Produces
    @ApplicationScoped
    AcceptFamilyInvitationUseCase acceptFamilyInvitation() {
        var delegate = new AcceptFamilyInvitation(invitations, members, clock);
        return (actor, invitationId) -> run(() -> delegate.execute(actor, invitationId));
    }

    @Produces
    @ApplicationScoped
    DeclineFamilyInvitationUseCase declineFamilyInvitation() {
        var delegate = new DeclineFamilyInvitation(invitations, clock);
        return (actor, invitationId) -> run(() -> delegate.execute(actor, invitationId));
    }

    @Produces
    @ApplicationScoped
    ListFamilyMembersUseCase listFamilyMembers() {
        var delegate = new ListFamilyMembers(groups, members);
        return (actor, familyId) -> call(() -> delegate.execute(actor, familyId));
    }

    @Produces
    @ApplicationScoped
    LeaveFamilyGroupUseCase leaveFamilyGroup() {
        var delegate = new LeaveFamilyGroup(groups, members, clock);
        return (actor, familyId) -> run(() -> delegate.execute(actor, familyId));
    }

    @Produces
    @ApplicationScoped
    RemoveFamilyMemberUseCase removeFamilyMember() {
        var delegate = new RemoveFamilyMember(groups, members, clock);
        return (actor, familyId, target) -> run(() -> delegate.execute(actor, familyId, target));
    }

    @Produces
    @ApplicationScoped
    TransferFamilyOwnershipUseCase transferFamilyOwnership() {
        var delegate = new TransferFamilyOwnership(groups, members);
        return (actor, familyId, target) -> run(() -> delegate.execute(actor, familyId, target));
    }

    private static void run(Runnable operation) {
        call(() -> {
            operation.run();
            return null;
        });
    }

    private static <T> T call(Callable<T> operation) {
        try {
            return QuarkusTransaction.joiningExisting().call(operation);
        } catch (FamilyException | IllegalArgumentException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            // Flush and deferred constraints can fail after the delegate returns.
            throw new FamilyException(FamilyWrites.isConflict(failure)
                    ? FamilyException.Reason.CONFLICT : FamilyException.Reason.PERSISTENCE_FAILURE);
        }
    }
}
