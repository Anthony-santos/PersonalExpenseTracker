package com.expensetracker.family.controller;

import com.expensetracker.family.application.usecase.AcceptFamilyInvitationUseCase;
import com.expensetracker.family.application.usecase.DeclineFamilyInvitationUseCase;
import com.expensetracker.family.application.usecase.ListReceivedInvitationsUseCase;
import com.expensetracker.shared.controller.AuthenticatedUser;
import io.quarkus.security.Authenticated;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

import static com.expensetracker.shared.controller.RequestIds.parse;

@Path("/api/v1")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class FamilyInvitationController {
    private final AuthenticatedUser actor;
    private final ListReceivedInvitationsUseCase inbox;
    private final AcceptFamilyInvitationUseCase accept;
    private final DeclineFamilyInvitationUseCase decline;

    public FamilyInvitationController(AuthenticatedUser actor,
                                      ListReceivedInvitationsUseCase inbox,
                                      AcceptFamilyInvitationUseCase accept,
                                      DeclineFamilyInvitationUseCase decline) {
        this.actor = actor;
        this.inbox = inbox;
        this.accept = accept;
        this.decline = decline;
    }

    @GET
    @Path("/users/me/invitations")
    public List<InvitationResponse> inbox() {
        return inbox.execute(actor.id()).stream().map(InvitationResponse::from).toList();
    }

    @POST
    @Path("/family-invitations/{id}/accept")
    public void accept(@PathParam("id") String id) {
        accept.execute(actor.id(), parse(id));
    }

    @POST
    @Path("/family-invitations/{id}/decline")
    public void decline(@PathParam("id") String id) {
        decline.execute(actor.id(), parse(id));
    }
}
