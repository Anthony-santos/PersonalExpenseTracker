package com.expensetracker.transaction.controller;

import com.expensetracker.transaction.application.usecase.*;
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
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/families/{familyId}/transactions")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class FamilyTransactionController {
    private final AuthenticatedUser actor;
    private final CreateFamilyTransactionUseCase create;
    private final ListFamilyTransactionsUseCase list;
    private final GetFamilyTransactionUseCase get;
    private final UpdateFamilyTransactionUseCase update;
    private final DeleteFamilyTransactionUseCase delete;

    public FamilyTransactionController(AuthenticatedUser actor,
            CreateFamilyTransactionUseCase create,
            ListFamilyTransactionsUseCase list,
            GetFamilyTransactionUseCase get,
            UpdateFamilyTransactionUseCase update,
            DeleteFamilyTransactionUseCase delete) {
        this.actor = actor;
        this.create = create;
        this.list = list;
        this.get = get;
        this.update = update;
        this.delete = delete;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    @APIResponseSchema(value = FamilyTransactionResponse.class, responseCode = "201", responseDescription = "Created")
    public Response create(@PathParam("familyId") String familyId, @NotNull @Valid TransactionRequest request, @Context UriInfo uri) {
        var result = create.execute(actor.id(), parse(familyId), request.command());
        var location = uri.getAbsolutePathBuilder().path(result.id().toString()).build();
        return Response.created(location).entity(FamilyTransactionResponse.from(result)).build();
    }

    @GET
    public TransactionPage<FamilyTransactionResponse> list(@PathParam("familyId") String familyId, @BeanParam TransactionFilters filters) {
        var page = list.execute(actor.id(), parse(familyId), filters.query());
        return TransactionPage.from(page, FamilyTransactionResponse::from);
    }

    @GET
    @Path("/{id}")
    public FamilyTransactionResponse get(@PathParam("familyId") String familyId, @PathParam("id") String id) {
        return FamilyTransactionResponse.from(get.execute(actor.id(), parse(familyId), parse(id)));
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public FamilyTransactionResponse update(@PathParam("familyId") String familyId, @PathParam("id") String id,
            @NotNull @Valid TransactionRequest request) {
        return FamilyTransactionResponse.from(update.execute(actor.id(), parse(familyId), parse(id), request.command()));
    }

    @DELETE
    @Path("/{id}")
    public void delete(@PathParam("familyId") String familyId, @PathParam("id") String id) {
        delete.execute(actor.id(), parse(familyId), parse(id));
    }
}
