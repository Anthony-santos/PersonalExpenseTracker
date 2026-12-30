package com.expensetracker.infrastructure.config;

import com.expensetracker.family.application.usecase.AuthorizeFamilyAccessUseCase;
import com.expensetracker.transaction.application.port.FamilyTransactionAccess;
import com.expensetracker.transaction.application.port.OwnedCategoryReader;
import com.expensetracker.transaction.application.port.TransactionRepository;
import com.expensetracker.transaction.application.usecase.*;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;
import java.util.UUID;

@ApplicationScoped
public class TransactionConfig {
    private final TransactionRepository repository;
    private final OwnedCategoryReader categories;
    private final FamilyTransactionAccess access;
    private final Clock clock;

    public TransactionConfig(TransactionRepository repository, OwnedCategoryReader categories,
                             AuthorizeFamilyAccessUseCase authorization, Clock clock) {
        this.repository = repository;
        this.categories = categories;
        this.access = new FamilyTransactionAccessAdapter(authorization);
        this.clock = clock;
    }

    @Produces
    @ApplicationScoped
    CreateTransactionUseCase createTransaction() {
        var delegate = new CreateTransaction(repository, categories, clock);
        return (actor, command) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, command));
    }

    @Produces
    @ApplicationScoped
    ListTransactionsUseCase listTransactions() {
        var delegate = new ListTransactions(repository, categories);
        return (actor, query) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, query));
    }

    @Produces
    @ApplicationScoped
    GetTransactionUseCase getTransaction() {
        var delegate = new GetTransaction(repository);
        return (actor, id) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, id));
    }

    @Produces
    @ApplicationScoped
    UpdateTransactionUseCase updateTransaction() {
        var delegate = new UpdateTransaction(repository, categories, clock);
        return (actor, id, command) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, id, command));
    }

    @Produces
    @ApplicationScoped
    DeleteTransactionUseCase deleteTransaction() {
        var delegate = new DeleteTransaction(repository);
        return (actor, id) -> QuarkusTransaction.joiningExisting()
                .run(() -> delegate.execute(actor, id));
    }

    @Produces
    @ApplicationScoped
    CreateFamilyTransactionUseCase createFamilyTransaction() {
        var delegate = new CreateFamilyTransaction(access, repository, categories, clock);
        return (actor, familyId, command) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, command));
    }

    @Produces
    @ApplicationScoped
    ListFamilyTransactionsUseCase listFamilyTransactions() {
        var delegate = new ListFamilyTransactions(access, repository, categories);
        return (actor, familyId, query) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, query));
    }

    @Produces
    @ApplicationScoped
    GetFamilyTransactionUseCase getFamilyTransaction() {
        var delegate = new GetFamilyTransaction(access, repository);
        return (actor, familyId, id) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, id));
    }

    @Produces
    @ApplicationScoped
    UpdateFamilyTransactionUseCase updateFamilyTransaction() {
        var delegate = new UpdateFamilyTransaction(access, repository, categories, clock);
        return (actor, familyId, id, command) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, id, command));
    }

    @Produces
    @ApplicationScoped
    DeleteFamilyTransactionUseCase deleteFamilyTransaction() {
        var delegate = new DeleteFamilyTransaction(access, repository);
        return (actor, familyId, id) -> QuarkusTransaction.joiningExisting()
                .run(() -> delegate.execute(actor, familyId, id));
    }
}
