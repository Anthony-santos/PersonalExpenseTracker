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

@Path("/api/v1/transactions")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class TransactionController {
    private final AuthenticatedUser actor;
    private final CreateTransactionUseCase create;
    private final ListTransactionsUseCase list;
    private final GetTransactionUseCase get;
    private final UpdateTransactionUseCase update;
    private final DeleteTransactionUseCase delete;

    public TransactionController(AuthenticatedUser actor,
            CreateTransactionUseCase create,
            ListTransactionsUseCase list,
            GetTransactionUseCase get,
            UpdateTransactionUseCase update,
            DeleteTransactionUseCase delete) {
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
    @APIResponseSchema(value = TransactionResponse.class, responseCode = "201", responseDescription = "Created")
    public Response create(@NotNull @Valid TransactionRequest request, @Context UriInfo uri) {
        var result = create.execute(actor.id(), request.command());
        var location = uri.getAbsolutePathBuilder().path(result.id().toString()).build();
        return Response.created(location).entity(TransactionResponse.from(result)).build();
    }

    @GET
    public TransactionPage<TransactionResponse> list(@BeanParam TransactionFilters filters) {
        var page = list.execute(actor.id(), filters.query());
        return TransactionPage.from(page, TransactionResponse::from);
    }

    @GET
    @Path("/{id}")
    public TransactionResponse get(@PathParam("id") String id) {
        return TransactionResponse.from(get.execute(actor.id(), parse(id)));
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public TransactionResponse update(@PathParam("id") String id,
            @NotNull @Valid TransactionRequest request) {
        return TransactionResponse.from(update.execute(actor.id(), parse(id), request.command()));
    }

    @DELETE
    @Path("/{id}")
    public void delete(@PathParam("id") String id) {
        delete.execute(actor.id(), parse(id));
    }
}
