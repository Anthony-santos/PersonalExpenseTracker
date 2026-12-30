package com.expensetracker.infrastructure.config;

import com.expensetracker.category.application.port.CategoryRepository;
import com.expensetracker.category.application.port.CategoryUsageReader;
import com.expensetracker.category.application.port.FamilyCategoryAccess;
import com.expensetracker.category.application.usecase.*;
import com.expensetracker.family.application.usecase.AuthorizeFamilyAccessUseCase;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import java.time.Clock;

@ApplicationScoped
public class CategoryConfig {
    private final CategoryRepository categories;
    private final FamilyCategoryAccess access;
    private final Clock clock;

    private final CategoryUsageReader usage;

    public CategoryConfig(CategoryRepository categories, CategoryUsageReader usage,
                          AuthorizeFamilyAccessUseCase authorization, Clock clock) {
        this.usage = usage;
        this.categories = categories;
        this.access = new FamilyCategoryAccessAdapter(authorization);
        this.clock = clock;
    }

    @Produces
    @ApplicationScoped
    CreateCategoryUseCase createCategory() {
        var delegate = new CreateCategory(categories, clock);
        return (actor, name, type) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, name, type));
    }

    @Produces
    @ApplicationScoped
    ListCategoriesUseCase listCategories() {
        var delegate = new ListCategories(categories);
        return (actor, type) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, type));
    }

    @Produces
    @ApplicationScoped
    GetCategoryUseCase getCategory() {
        var delegate = new GetCategory(categories);
        return (actor, id) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, id));
    }

    @Produces
    @ApplicationScoped
    UpdateCategoryUseCase updateCategory() {
        var delegate = new UpdateCategory(categories, usage);
        return (actor, id, name, type) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, id, name, type));
    }

    @Produces
    @ApplicationScoped
    DeleteCategoryUseCase deleteCategory() {
        var delegate = new DeleteCategory(categories, usage);
        return (actor, id) -> QuarkusTransaction.joiningExisting()
                .run(() -> delegate.execute(actor, id));
    }

    @Produces
    @ApplicationScoped
    CreateFamilyCategoryUseCase createFamilyCategory() {
        var delegate = new CreateFamilyCategory(access, categories, clock);
        return (actor, familyId, name, type) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, name, type));
    }

    @Produces
    @ApplicationScoped
    ListFamilyCategoriesUseCase listFamilyCategories() {
        var delegate = new ListFamilyCategories(access, categories);
        return (actor, familyId, type) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, type));
    }

    @Produces
    @ApplicationScoped
    GetFamilyCategoryUseCase getFamilyCategory() {
        var delegate = new GetFamilyCategory(access, categories);
        return (actor, familyId, id) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, id));
    }

    @Produces
    @ApplicationScoped
    UpdateFamilyCategoryUseCase updateFamilyCategory() {
        var delegate = new UpdateFamilyCategory(access, categories, usage);
        return (actor, familyId, id, name, type) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, familyId, id, name, type));
    }

    @Produces
    @ApplicationScoped
    DeleteFamilyCategoryUseCase deleteFamilyCategory() {
        var delegate = new DeleteFamilyCategory(access, categories, usage);
        return (actor, familyId, id) -> QuarkusTransaction.joiningExisting()
                .run(() -> delegate.execute(actor, familyId, id));
    }
}
