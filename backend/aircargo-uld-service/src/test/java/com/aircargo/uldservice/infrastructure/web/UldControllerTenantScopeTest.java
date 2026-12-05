package com.aircargo.uldservice.infrastructure.web;

import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.common.idempotency.JdbcIdempotencyService;
import com.aircargo.uldservice.application.command.UldCommandHandler;
import com.aircargo.uldservice.application.dto.UldDTO;
import com.aircargo.uldservice.application.query.UldQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * El controlador no debe devolver ULDs de otra aerolínea aunque el cliente
 * envíe {@code ?airlineId=} ajeno o pida un id que no le pertenece.
 */
class UldControllerTenantScopeTest {

    private static final UUID AIRLINE_A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID AIRLINE_B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final UUID ULD_ID = UUID.randomUUID();

    private final UldQueryService uldQueryService = mock(UldQueryService.class);
    private final UldCommandHandler uldCommandHandler = mock(UldCommandHandler.class);
    private final UldController controller = new UldController(
            uldQueryService, uldCommandHandler, mock(JdbcIdempotencyService.class), new ObjectMapper());

    private static UserPrincipal user(UUID airline) {
        return new UserPrincipal("11111111-1111-1111-1111-111111111111", "OPERATIONS",
                airline.toString(), "op@airline.com", "Operador");
    }

    private static UldDTO uldOf(UUID airline) {
        UldDTO dto = new UldDTO();
        dto.setId(ULD_ID);
        dto.setAirlineId(airline);
        dto.setUldNumber("AAD12345UP");
        return dto;
    }

    @Test
    void getAll_forcesPrincipalAirlineEvenIfClientSendsAnother() {
        when(uldQueryService.getAll(AIRLINE_A, null)).thenReturn(List.of(uldOf(AIRLINE_A)));

        List<UldDTO> result = controller.getAll(AIRLINE_B, null, user(AIRLINE_A));

        assertEquals(1, result.size());
        verify(uldQueryService).getAll(AIRLINE_A, null);
        verify(uldQueryService, never()).getAll(AIRLINE_B, null);
    }

    @Test
    void getById_returnsNotFoundForAnotherAirline() {
        when(uldQueryService.getById(ULD_ID)).thenReturn(Optional.of(uldOf(AIRLINE_B)));

        ResponseEntity<UldDTO> response = controller.getById(ULD_ID, user(AIRLINE_A));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void getById_returnsOwnAirlineUld() {
        when(uldQueryService.getById(ULD_ID)).thenReturn(Optional.of(uldOf(AIRLINE_A)));

        ResponseEntity<UldDTO> response = controller.getById(ULD_ID, user(AIRLINE_A));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void delete_crossTenantIsNotFoundAndDoesNotDelete() {
        when(uldQueryService.getById(ULD_ID)).thenReturn(Optional.of(uldOf(AIRLINE_B)));

        ResponseEntity<Void> response = controller.delete(ULD_ID, user(AIRLINE_A), null);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(uldCommandHandler, never()).delete(any());
    }
}