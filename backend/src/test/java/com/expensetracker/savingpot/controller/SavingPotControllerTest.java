package com.expensetracker.savingpot.controller;

import com.expensetracker.savingpot.application.exception.SavingPotException;
import com.expensetracker.savingpot.application.model.MovementResult;
import com.expensetracker.savingpot.application.usecase.*;
import com.expensetracker.savingpot.domain.SavingPotMovement;
import com.expensetracker.shared.controller.AuthenticatedUser;
import com.expensetracker.shared.controller.ProblemMapper;
import com.expensetracker.shared.controller.StrictJsonReader;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SavingPotControllerTest {
    private final UUID actor = UUID.randomUUID();
    private final UUID family = UUID.randomUUID();
    private final UUID pot = UUID.randomUUID();
    private final AuthenticatedUser user = mock(AuthenticatedUser.class);
    private final SetSavingPotBalanceUseCase balance = mock(SetSavingPotBalanceUseCase.class);
    private final SavingPotController controller = new SavingPotController(user, mock(CreateSavingPotUseCase.class),
            mock(ListSavingPotsUseCase.class), mock(GetSavingPotUseCase.class), mock(UpdateSavingPotUseCase.class),
            mock(ArchiveSavingPotUseCase.class), balance, mock(ListSavingPotMovementsUseCase.class));

    @Test
    void distinguishesOmissionFromClear() throws Exception {
        var reader = new StrictJsonReader().apply(new ObjectMapper(), UpdateSavingPotRequest.class);
        UpdateSavingPotRequest rename = reader.readValue("{\"name\":\"Trip\",\"version\":1}");
        UpdateSavingPotRequest clear = reader.readValue("{\"targetAmount\":null,\"version\":1}");
        assertFalse(rename.targetSpecified());
        assertTrue(clear.targetSpecified());
        assertNull(clear.targetAmount());
        assertThrows(JsonProcessingException.class, () -> reader.readValue("{\"name\":null}"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"version\":1.5}", "{\"version\":\"1\"}", "{\"amountChanged\":12}",
            "{\"newBalance\":\"12\"}", "{\"createdBy\":\"fake\"}", "{\"version\":1,\"version\":2}", "{} {}"})
    void rejectsCoercionAndClientControlledAuditFields(String json) {
        var reader = new StrictJsonReader().apply(new ObjectMapper(), SetBalanceRequest.class);
        assertThrows(JsonProcessingException.class, () -> reader.readValue(json));
    }

    @Test
    void signedReceiptUsesAuthenticatedActorAndBothIds() {
        when(user.id()).thenReturn(actor);
        var movement = new SavingPotMovement(UUID.randomUUID(), pot, BigDecimal.TEN, BigDecimal.ONE,
                "Correction", actor, Instant.EPOCH);
        when(balance.execute(actor, family, pot, 1, BigDecimal.ONE, "Correction"))
                .thenReturn(Optional.of(new MovementResult(movement, 2)));
        var response = controller.setBalance(family.toString(), pot.toString(),
                new SetBalanceRequest(BigDecimal.ONE, 1L, "Correction"));
        assertEquals(201, response.getStatus());
        var receipt = assertInstanceOf(MovementReceipt.class, response.getEntity());
        assertEquals(new BigDecimal("-9.00"), receipt.amountChanged());
        assertEquals(2, receipt.version());
        assertEquals(actor, receipt.createdBy());
    }

    @Test
    void unchangedBalanceHasNoBody() {
        when(user.id()).thenReturn(actor);
        var response = controller.setBalance(family.toString(), pot.toString(), new SetBalanceRequest(BigDecimal.ZERO, 1L, null));
        verify(balance).execute(actor, family, pot, 1, BigDecimal.ZERO, null);
        assertEquals(204, response.getStatus());
        assertNull(response.getEntity());
    }

    @ParameterizedTest
    @CsvSource({"NOT_FOUND,404", "INSUFFICIENT_PERMISSION,403", "ARCHIVED,409", "DUPLICATE_NAME,409",
            "STALE_VERSION,409", "CONFLICT,409", "PERSISTENCE_FAILURE,500"})
    void mapsFailures(SavingPotException.Reason reason, int status) {
        var uri = mock(UriInfo.class);
        when(uri.getRequestUri()).thenReturn(URI.create("/api/v1/families/id/saving-pots"));
        var response = new ProblemMapper().savingPot(new SavingPotException(reason), uri);
        assertEquals(status, response.getStatus());
        assertEquals("application/problem+json", response.getMediaType().toString());
        assertFalse(response.getEntity().toString().contains(reason.name()));
    }
}
