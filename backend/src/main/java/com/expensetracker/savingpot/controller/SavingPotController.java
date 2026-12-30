package com.expensetracker.savingpot.controller;

import com.expensetracker.savingpot.application.usecase.*;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.StrictJsonReader;
import io.quarkus.resteasy.reactive.jackson.CustomDeserialization;
import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;

import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/families/{familyId}/saving-pots")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class SavingPotController {
    private final AuthenticatedUser actor;
    private final CreateSavingPotUseCase create;
    private final ListSavingPotsUseCase list;
    private final GetSavingPotUseCase get;
    private final UpdateSavingPotUseCase update;
    private final ArchiveSavingPotUseCase archive;
    private final SetSavingPotBalanceUseCase balance;
    private final ListSavingPotMovementsUseCase history;

    public SavingPotController(AuthenticatedUser actor, CreateSavingPotUseCase create, ListSavingPotsUseCase list,
                               GetSavingPotUseCase get, UpdateSavingPotUseCase update, ArchiveSavingPotUseCase archive,
                               SetSavingPotBalanceUseCase balance, ListSavingPotMovementsUseCase history) {
        this.actor = actor;
        this.create = create;
        this.list = list;
        this.get = get;
        this.update = update;
        this.archive = archive;
        this.balance = balance;
        this.history = history;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    @APIResponseSchema(value = SavingPotResponse.class, responseCode = "201", responseDescription = "Created")
    public Response create(@PathParam("familyId") String family, @NotNull @Valid CreateSavingPotRequest request,
                           @Context UriInfo uri) {
        var result = create.execute(actor.id(), parse(family), request.name(), request.initialBalance(), request.targetAmount());
        var location = uri.getAbsolutePathBuilder().path(result.pot().id().toString()).build();
        return Response.created(location).entity(SavingPotResponse.from(result)).build();
    }

    @GET
    public List<SavingPotResponse> list(@PathParam("familyId") String family) {
        return list.execute(actor.id(), parse(family)).stream().map(SavingPotResponse::from).toList();
    }

    @GET
    @Path("/{potId}")
    public SavingPotResponse get(@PathParam("familyId") String family, @PathParam("potId") String pot) {
        return SavingPotResponse.from(get.execute(actor.id(), parse(family), parse(pot)));
    }

    @PATCH
    @Path("/{potId}")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public SavingPotResponse update(@PathParam("familyId") String family, @PathParam("potId") String pot,
                                    @NotNull @Valid UpdateSavingPotRequest request) {
        return SavingPotResponse.from(update.execute(actor.id(), parse(family), parse(pot), request.version,
                request.name, request.targetSpecified(), request.targetAmount()));
    }

    @POST
    @Path("/{potId}/archive")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public void archive(@PathParam("familyId") String family, @PathParam("potId") String pot,
                        @NotNull @Valid ArchiveSavingPotRequest request) {
        archive.execute(actor.id(), parse(family), parse(pot), request.version());
    }

    @POST
    @Path("/{potId}/movements")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    @APIResponseSchema(value = MovementReceipt.class, responseCode = "201", responseDescription = "Balance changed")
    @APIResponse(responseCode = "204", description = "Balance unchanged")
    public Response setBalance(@PathParam("familyId") String family, @PathParam("potId") String pot,
                               @NotNull @Valid SetBalanceRequest request) {
        return balance.execute(actor.id(), parse(family), parse(pot), request.version(),
                        request.newBalance(), request.description())
                .map(result -> Response.status(Response.Status.CREATED).entity(MovementReceipt.from(result)).build())
                .orElseGet(() -> Response.noContent().build());
    }

    @GET
    @Path("/{potId}/movements")
    public List<MovementResponse> history(@PathParam("familyId") String family, @PathParam("potId") String pot) {
        return history.execute(actor.id(), parse(family), parse(pot)).stream().map(MovementResponse::from).toList();
    }
}
