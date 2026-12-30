package com.expensetracker.family.controller;

import com.expensetracker.family.application.usecase.ArchiveFamilyGroupUseCase;
import com.expensetracker.family.application.usecase.CreateFamilyGroupUseCase;
import com.expensetracker.family.application.usecase.GetFamilyGroupUseCase;
import com.expensetracker.family.application.usecase.InviteFamilyMemberUseCase;
import com.expensetracker.family.application.usecase.ListFamilyGroupsUseCase;
import com.expensetracker.family.application.usecase.UpdateFamilyGroupUseCase;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.StrictJsonReader;
import io.quarkus.resteasy.reactive.jackson.CustomDeserialization;
import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponseSchema;

import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/families")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class FamilyController {
    private final AuthenticatedUser actor;
    private final CreateFamilyGroupUseCase create;
    private final ListFamilyGroupsUseCase list;
    private final GetFamilyGroupUseCase get;
    private final UpdateFamilyGroupUseCase update;
    private final ArchiveFamilyGroupUseCase archive;
    private final InviteFamilyMemberUseCase invite;

    public FamilyController(AuthenticatedUser actor,
                            CreateFamilyGroupUseCase create,
                            ListFamilyGroupsUseCase list,
                            GetFamilyGroupUseCase get,
                            UpdateFamilyGroupUseCase update,
                            ArchiveFamilyGroupUseCase archive,
                            InviteFamilyMemberUseCase invite) {
        this.actor = actor;
        this.create = create;
        this.list = list;
        this.get = get;
        this.update = update;
        this.archive = archive;
        this.invite = invite;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    @APIResponseSchema(value = FamilyResponse.class, responseCode = "201", responseDescription = "Created")
    public Response create(@NotNull @Valid FamilyNameRequest request, @Context UriInfo uri) {
        var result = create.execute(actor.id(), request.name());
        var location = uri.getAbsolutePathBuilder().path(result.id().toString()).build();
        return Response.created(location).entity(FamilyResponse.from(result)).build();
    }

    @POST
    @Path("/{id}/invitations")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    @APIResponseSchema(value = InvitationResponse.class, responseCode = "201", responseDescription = "Created")
    public Response invite(@PathParam("id") String id, @NotNull @Valid InviteMemberRequest request) {
        var result = invite.execute(actor.id(), parse(id), parse(request.invitedUserId()));
        return Response.status(Response.Status.CREATED).entity(InvitationResponse.from(result)).build();
    }

    @GET
    public List<FamilyResponse> list() {
        return list.execute(actor.id()).stream().map(FamilyResponse::from).toList();
    }

    @GET
    @Path("/{id}")
    public FamilyResponse get(@PathParam("id") String id) {
        return FamilyResponse.from(get.execute(actor.id(), parse(id)));
    }

    @PATCH
    @Path("/{id}")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public FamilyResponse update(@PathParam("id") String id, @NotNull @Valid FamilyNameRequest request) {
        return FamilyResponse.from(update.execute(actor.id(), parse(id), request.name()));
    }

    @POST
    @Path("/{id}/archive")
    public void archive(@PathParam("id") String id) {
        archive.execute(actor.id(), parse(id));
    }
}
