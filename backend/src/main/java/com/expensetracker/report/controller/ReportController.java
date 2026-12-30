package com.expensetracker.report.controller;

import com.expensetracker.report.application.model.*;
import com.expensetracker.report.application.usecase.*;
import com.expensetracker.shared.controller.AuthenticatedUser;
import io.quarkus.security.Authenticated;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/reports")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class ReportController {
    private final AuthenticatedUser actor;
    private final GetPersonalMonthlySummaryUseCase personal;
    private final GetPersonalExpensesByCategoryUseCase expenses;

    public ReportController(AuthenticatedUser actor,
            GetPersonalMonthlySummaryUseCase personal,
            GetPersonalExpensesByCategoryUseCase expenses) {
        this.actor = actor;
        this.personal = personal;
        this.expenses = expenses;
    }

    public record Summary(String month, String currency, BigDecimal totalIncome, BigDecimal totalExpenses,
                          BigDecimal balance) {
        static Summary from(MonthlySummary result) {
            return new Summary(result.month().month().toString(), result.currency(), result.totalIncome(),
                    result.totalExpenses(), result.balance());
        }
    }

    public record PersonalExpenses(String month, String currency, BigDecimal totalExpenses,
                                   BigDecimal restrictedTotal, List<CategoryReport.Category> categories) {}
    @GET
    @Path("monthly")
    public Summary monthly(@QueryParam("month") String month) {
        return Summary.from(personal.execute(actor.id(), month(month)));
    }

    @GET
    @Path("categories")
    public PersonalExpenses expenses(@QueryParam("month") String month) {
        var result = expenses.execute(actor.id(), month(month));
        return new PersonalExpenses(month, result.currency(), result.total(), result.restrictedTotal(),
                result.visibleCategories());
    }

    static ReportMonth month(String value) {
        if (value == null || !value.matches("[0-9]{4}-(0[1-9]|1[0-2])")) {
            throw new IllegalArgumentException("Expected YYYY-MM");
        }
        return new ReportMonth(YearMonth.parse(value));
    }
}
