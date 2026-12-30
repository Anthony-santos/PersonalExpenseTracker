package com.expensetracker.report.controller;

import com.expensetracker.report.application.model.*;
import com.expensetracker.report.application.usecase.*;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.domain.TransactionType;
import io.quarkus.security.Authenticated;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.math.BigDecimal;
import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/families/{id}/reports")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class FamilyReportController {
    private final AuthenticatedUser actor;
    private final GetFamilyMonthlySummaryUseCase family;
    private final GetFamilyByCategoryUseCase categories;
    private final GetFamilySavingPotsUseCase pots;

    public FamilyReportController(AuthenticatedUser actor,
            GetFamilyMonthlySummaryUseCase family,
            GetFamilyByCategoryUseCase categories,
            GetFamilySavingPotsUseCase pots) {
        this.actor = actor;
        this.family = family;
        this.categories = categories;
        this.pots = pots;
    }

    public record FamilyExpenses(String month, String currency, BigDecimal totalExpenses,
                                 List<CategoryReport.Category> categories) {}
    public record FamilyIncome(String month, String currency, BigDecimal totalIncome,
                               List<CategoryReport.Category> categories) {}
    public record Reserves(String currency, BigDecimal totalActiveBalance, List<SavingPotReport.Pot> pots) {}
    @GET
    @Path("monthly-summary")
    public ReportController.Summary monthly(@PathParam("id") String id, @QueryParam("month") String month) {
        return ReportController.Summary.from(family.execute(actor.id(), parse(id), ReportController.month(month)));
    }

    @GET
    @Path("expenses-by-category")
    public FamilyExpenses expenses(@PathParam("id") String id, @QueryParam("month") String month) {
        var result = categories.execute(actor.id(), parse(id), ReportController.month(month), TransactionType.EXPENSE);
        return new FamilyExpenses(month, result.currency(), result.total(), result.visibleCategories());
    }

    @GET
    @Path("income-by-category")
    public FamilyIncome income(@PathParam("id") String id, @QueryParam("month") String month) {
        var result = categories.execute(actor.id(), parse(id), ReportController.month(month), TransactionType.INCOME);
        return new FamilyIncome(month, result.currency(), result.total(), result.visibleCategories());
    }

    @GET
    @Path("saving-pots")
    public Reserves reserves(@PathParam("id") String id) {
        var result = pots.execute(actor.id(), parse(id));
        return new Reserves(result.currency(), result.totalActiveBalance(), result.pots());
    }
}
