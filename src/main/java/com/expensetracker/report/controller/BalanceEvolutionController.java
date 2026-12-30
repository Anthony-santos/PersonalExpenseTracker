package com.expensetracker.report.controller;

import com.expensetracker.report.application.model.*;
import com.expensetracker.report.application.usecase.*;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.domain.DateRange;
import io.quarkus.security.Authenticated;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/families/{id}/saving-pots/{potId}/reports")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class BalanceEvolutionController {
    private final AuthenticatedUser actor;
    private final GetBalanceEvolutionUseCase evolution;

    public BalanceEvolutionController(AuthenticatedUser actor,
            GetBalanceEvolutionUseCase evolution) {
        this.actor = actor;
        this.evolution = evolution;
    }

    public record Movement(Instant changedAt, BigDecimal previousBalance, BigDecimal newBalance,
                           BigDecimal amountChanged) {}
    public record History(String currency, BigDecimal totalIncreases, BigDecimal totalWithdrawals,
                          List<Movement> points) {}

    @GET
    @Path("balance-evolution")
    public History history(@PathParam("id") String id, @PathParam("potId") String pot,
                           @QueryParam("startDate") String start, @QueryParam("endDate") String end) {
        var result = evolution.execute(actor.id(), parse(id), parse(pot), new DateRange(date(start), date(end)));
        var points = result.points().stream().map(p -> new Movement(p.changedAt(), p.previousBalance(),
                p.newBalance(), p.amountChanged())).toList();
        return new History(result.currency(), result.totalIncreases(), result.totalWithdrawals(), points);
    }

    private static LocalDate date(String value) {
        if (value == null) return null;
        try {
            if (value.length() != 10) throw new IllegalArgumentException("Expected YYYY-MM-DD");
            return LocalDate.parse(value);
        } catch (DateTimeParseException invalid) {
            throw new IllegalArgumentException("Invalid date");
        }
    }
}
