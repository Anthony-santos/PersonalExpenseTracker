package com.expensetracker.family.controller;

import com.expensetracker.family.application.usecase.LeaveFamilyGroupUseCase;
import com.expensetracker.family.application.usecase.ListFamilyMembersUseCase;
import com.expensetracker.family.application.usecase.RemoveFamilyMemberUseCase;
import com.expensetracker.family.application.usecase.TransferFamilyOwnershipUseCase;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.StrictJsonReader;
import io.quarkus.resteasy.reactive.jackson.CustomDeserialization;
import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1/families/{id}")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class FamilyMemberController {
    private final AuthenticatedUser actor;
    private final ListFamilyMembersUseCase members;
    private final LeaveFamilyGroupUseCase leave;
    private final RemoveFamilyMemberUseCase remove;
    private final TransferFamilyOwnershipUseCase transfer;

    public FamilyMemberController(AuthenticatedUser actor,
                                  ListFamilyMembersUseCase members,
                                  LeaveFamilyGroupUseCase leave,
                                  RemoveFamilyMemberUseCase remove,
                                  TransferFamilyOwnershipUseCase transfer) {
        this.actor = actor;
        this.members = members;
        this.leave = leave;
        this.remove = remove;
        this.transfer = transfer;
    }

    @GET
    @Path("/members")
    public List<MemberResponse> members(@PathParam("id") String id) {
        return members.execute(actor.id(), parse(id)).stream().map(MemberResponse::from).toList();
    }

    @POST
    @Path("/leave")
    public void leave(@PathParam("id") String id) {
        leave.execute(actor.id(), parse(id));
    }

    @DELETE
    @Path("/members/{userId}")
    public void remove(@PathParam("id") String id, @PathParam("userId") String userId) {
        remove.execute(actor.id(), parse(id), parse(userId));
    }

    @POST
    @Path("/transfer-ownership")
    @Consumes(MediaType.APPLICATION_JSON)
    @CustomDeserialization(StrictJsonReader.class)
    public void transfer(@PathParam("id") String id, @NotNull @Valid TransferOwnershipRequest request) {
        transfer.execute(actor.id(), parse(id), parse(request.userId()));
    }
}
