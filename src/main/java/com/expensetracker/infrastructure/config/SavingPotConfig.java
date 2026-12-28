package com.expensetracker.infrastructure.config;

import com.expensetracker.family.application.usecase.AuthorizeFamilyAccessUseCase;
import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.port.FamilySavingPotAccess;
import com.expensetracker.savingpot.application.port.SavingPotRepository;
import com.expensetracker.savingpot.application.usecase.*;
import com.expensetracker.savingpot.persistence.SavingPotFailures;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;
import java.util.concurrent.Callable;

@ApplicationScoped
public class SavingPotConfig {
    private final FamilySavingPotAccess access;
    private final SavingPotRepository pots;
    private final Clock clock;

    public SavingPotConfig(AuthorizeFamilyAccessUseCase authorization, SavingPotRepository pots, Clock clock) {
        this.access = new FamilySavingPotAccessAdapter(authorization);
        this.pots = pots;
        this.clock = clock;
    }

    @Produces
    @ApplicationScoped
    CreateSavingPotUseCase createSavingPot() {
        var delegate = new CreateSavingPot(access, pots, clock);
        return (actor, family, name, balance, target) ->
                call(() -> delegate.execute(actor, family, name, balance, target));
    }

    @Produces
    @ApplicationScoped
    ListSavingPotsUseCase listSavingPots() {
        var delegate = new ListSavingPots(access, pots);
        return (actor, family) ->
                call(() -> delegate.execute(actor, family));
    }

    @Produces
    @ApplicationScoped
    GetSavingPotUseCase getSavingPot() {
        var delegate = new GetSavingPot(access, pots);
        return (actor, family, id) ->
                call(() -> delegate.execute(actor, family, id));
    }

    @Produces
    @ApplicationScoped
    UpdateSavingPotUseCase updateSavingPot() {
        var delegate = new UpdateSavingPot(access, pots, clock);
        return (actor, family, id, version, name, specified, target) ->
                call(() -> delegate.execute(actor, family, id, version, name, specified, target));
    }

    @Produces
    @ApplicationScoped
    ArchiveSavingPotUseCase archiveSavingPot() {
        var delegate = new ArchiveSavingPot(access, pots, clock);
        return (actor, family, id, version) -> call(() -> {
            delegate.execute(actor, family, id, version);
            return null;
        });
    }

    @Produces
    @ApplicationScoped
    SetSavingPotBalanceUseCase setSavingPotBalance() {
        var delegate = new SetSavingPotBalance(access, pots, clock);
        return (actor, family, id, version, balance, description) ->
                call(() -> delegate.execute(actor, family, id, version, balance, description));
    }

    @Produces
    @ApplicationScoped
    ListSavingPotMovementsUseCase listSavingPotMovements() {
        var delegate = new ListSavingPotMovements(access, pots);
        return (actor, family, id) ->
                call(() -> delegate.execute(actor, family, id));
    }

    private static <T> T call(Callable<T> operation) {
        try {
            return QuarkusTransaction.joiningExisting().call(operation);
        } catch (SavingPotException | IllegalArgumentException expected) {
            throw expected;
        } catch (RuntimeException failure) {
            // The version or a deferred database constraint can fail during commit.
            throw SavingPotFailures.translate(failure);
        }
    }
}
