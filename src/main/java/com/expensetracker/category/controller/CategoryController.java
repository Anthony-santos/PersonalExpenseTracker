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

@Path("/api/v1/categories")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class CategoryController {
    private final AuthenticatedUser actor;
    private final CreateCategoryUseCase create;
    private final ListCategoriesUseCase list;
    private final GetCategoryUseCase get;
    private final UpdateCategoryUseCase update;
    private final DeleteCategoryUseCase delete;

    public CategoryController(AuthenticatedUser actor,
            CreateCategoryUseCase create,
            ListCategoriesUseCase list,
            GetCategoryUseCase get,
            UpdateCategoryUseCase update,
            DeleteCategoryUseCase delete) {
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
    @APIResponseSchema(value = CategoryResponse.class, responseCode = "201", responseDescription = "Created")
    public Response create(@NotNull @Valid CategoryRequest request, @Context UriInfo uri) {
        var result = create.execute(actor.id(), request.name(), request.transactionType());
        var location = uri.getAbsolutePathBuilder().path(result.id().toString()).build();
        return Response.created(location).entity(CategoryResponse.from(result)).build();
    }

    @GET
    public List<CategoryResponse> list(@QueryParam("type") List<String> types) {
        return list.execute(actor.id(), CategoryRequest.filter(types))
                .stream().map(CategoryResponse::from).toList();
    }

    @GET
    @Path("/{id}")
    public CategoryResponse get(@PathParam("id") String id) {
        return CategoryResponse.from(get.execute(actor.id(), parse(id)));
    }

    @PUT
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public CategoryResponse update(@PathParam("id") String id,
            @NotNull @Valid CategoryRequest request) {
        return CategoryResponse.from(update.execute(actor.id(), parse(id), request.name(), request.transactionType()));
    }

    @DELETE
    @Path("/{id}")
    public void delete(@PathParam("id") String id) {
        delete.execute(actor.id(), parse(id));
    }
}
