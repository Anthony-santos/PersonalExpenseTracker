package com.expensetracker.category.controller;

import com.expensetracker.category.application.usecase.*;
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

import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/families/{familyId}/categories")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class FamilyCategoryController {
    private final AuthenticatedUser actor;
    private final CreateFamilyCategoryUseCase create;
    private final ListFamilyCategoriesUseCase list;
    private final GetFamilyCategoryUseCase get;
    private final UpdateFamilyCategoryUseCase update;
    private final DeleteFamilyCategoryUseCase delete;

    public FamilyCategoryController(AuthenticatedUser actor,
            CreateFamilyCategoryUseCase create,
            ListFamilyCategoriesUseCase list,
            GetFamilyCategoryUseCase get,
            UpdateFamilyCategoryUseCase update,
            DeleteFamilyCategoryUseCase delete) {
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
    @APIResponseSchema(value = FamilyCategoryResponse.class, responseCode = "201", responseDescription = "Created")
    public Response create(@PathParam("familyId") String familyId, @NotNull @Valid CategoryRequest request, @Context UriInfo uri) {
        var result = create.execute(actor.id(), parse(familyId), request.name(), request.transactionType());
        var location = uri.getAbsolutePathBuilder().path(result.id().toString()).build();
        return Response.created(location).entity(FamilyCategoryResponse.from(result)).build();
    }

    @GET
    public List<FamilyCategoryResponse> list(@PathParam("familyId") String familyId, @QueryParam("type") List<String> types) {
        return list.execute(actor.id(), parse(familyId), CategoryRequest.filter(types))
                .stream().map(FamilyCategoryResponse::from).toList();
    }

    @GET
    @Path("/{id}")
    public FamilyCategoryResponse get(@PathParam("familyId") String familyId, @PathParam("id") String id) {
        return FamilyCategoryResponse.from(get.execute(actor.id(), parse(familyId), parse(id)));
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public FamilyCategoryResponse update(@PathParam("familyId") String familyId, @PathParam("id") String id,
            @NotNull @Valid CategoryRequest request) {
        return FamilyCategoryResponse.from(update.execute(actor.id(), parse(familyId), parse(id), request.name(), request.transactionType()));
    }

    @DELETE
    @Path("/{id}")
    public void delete(@PathParam("familyId") String familyId, @PathParam("id") String id) {
        delete.execute(actor.id(), parse(familyId), parse(id));
    }
}
