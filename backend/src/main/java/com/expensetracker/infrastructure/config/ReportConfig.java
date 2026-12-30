package com.expensetracker.infrastructure.config;

import com.expensetracker.family.application.model.FamilyPermission;
import com.expensetracker.family.application.usecase.AuthorizeFamilyAccessUseCase;
import com.expensetracker.report.application.port.FamilyReportAccess;
import com.expensetracker.report.application.port.ReportQuery;
import com.expensetracker.report.application.usecase.*;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class ReportConfig {
    private final FamilyReportAccess access;
    private final ReportQuery query;

    public ReportConfig(AuthorizeFamilyAccessUseCase authorization, ReportQuery query) {
        this.access = (actor, family) -> authorization.execute(actor, family, FamilyPermission.READ);
        this.query = query;
    }

    @Produces
    GetPersonalMonthlySummaryUseCase personalMonthly() {
        return new GetPersonalMonthlySummary(query);
    }

    @Produces
    GetPersonalExpensesByCategoryUseCase personalExpenses() {
        return new GetPersonalExpensesByCategory(query);
    }

    @Produces
    GetFamilyMonthlySummaryUseCase familyMonthly() {
        var delegate = new GetFamilyMonthlySummary(access, query);
        return (actor, family, month) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, family, month));
    }

    @Produces
    GetFamilyByCategoryUseCase familyCategories() {
        var delegate = new GetFamilyByCategory(access, query);
        return (actor, family, month, type) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, family, month, type));
    }

    @Produces
    GetFamilySavingPotsUseCase pots() {
        var delegate = new GetFamilySavingPots(access, query);
        return (actor, family) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, family));
    }

    @Produces
    GetBalanceEvolutionUseCase evolution() {
        var delegate = new GetBalanceEvolution(access, query);
        return (actor, family, pot, range) -> QuarkusTransaction.joiningExisting()
                .call(() -> delegate.execute(actor, family, pot, range));
    }
}
