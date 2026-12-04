package com.aircargo.loadplanningservice.application.usecase;

import com.aircargo.feign.dto.FlightDTO;
import com.aircargo.feign.dto.MawbDTO;
import com.aircargo.loadplanningservice.application.dto.LoadPlanningDTO;
import com.aircargo.loadplanningservice.application.port.FlightEventPublisher;
import com.aircargo.loadplanningservice.application.port.FlightGateway;
import com.aircargo.loadplanningservice.application.port.MawbGateway;
import com.aircargo.loadplanningservice.application.port.UldGateway;
import com.aircargo.loadplanningservice.application.query.LoadPlanningQueryService;
import com.aircargo.loadplanningservice.application.command.LoadPlanningCommandHandler;
import com.aircargo.loadplanningservice.infrastructure.service.WeightBalanceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoadPlanningCommandHandlerTest {

    @Mock
    private FlightGateway flightGateway;
    @Mock
    private UldGateway uldGateway;
    @Mock
    private MawbGateway mawbGateway;
    @Mock
    private FlightEventPublisher flightEventPublisher;
    @Mock
    private WeightBalanceService weightBalanceService;
    @Mock
    private LoadPlanningQueryService queryService;

    private LoadPlanningCommandHandler command;

    private UUID flightId;

    @BeforeEach
    void setUp() {
        command = new LoadPlanningCommandHandler(flightGateway, uldGateway, mawbGateway, flightEventPublisher, weightBalanceService, queryService);
        flightId = UUID.randomUUID();
    }

    private FlightDTO departedFlight() {
        FlightDTO f = new FlightDTO();
        f.setId(flightId);
        f.setFlightNumber("0403");
        f.setStatus("DEPARTED");
        f.setAircraftType("B767");
        return f;
    }

    private LoadPlanningDTO plan() {
        LoadPlanningDTO p = new LoadPlanningDTO();
        p.setFlightId(flightId);
        return p;
    }

    private int statusOf(Executable call) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, call);
        return ex.getStatusCode().value();
    }

    // ---------- recoverLoadPlan: validacion de la excepcion ----------

    @Test
    void recoverLoadPlan_rejectsMissingExceptionType() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                statusOf(() -> command.recoverLoadPlan(flightId, null, "storm")));

        verify(flightGateway, never()).updateFlightStatus(any(), any());
        verify(uldGateway, never()).recoverFlight(any());
    }

    @Test
    void recoverLoadPlan_rejectsBlankExceptionType() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                statusOf(() -> command.recoverLoadPlan(flightId, "   ", "storm")));

        verify(flightGateway, never()).updateFlightStatus(any(), any());
    }

    @Test
    void recoverLoadPlan_rejectsUnknownExceptionType() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                statusOf(() -> command.recoverLoadPlan(flightId, "COFFEE_BREAK", "storm")));

        verify(flightGateway, never()).updateFlightStatus(any(), any());
        verify(uldGateway, never()).recoverFlight(any());
    }

    @Test
    void recoverLoadPlan_rejectsMissingReason() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                statusOf(() -> command.recoverLoadPlan(flightId, "FLIGHT_PROBLEM", "  ")));

        verify(flightGateway, never()).updateFlightStatus(any(), any());
        verify(uldGateway, never()).recoverFlight(any());
    }

    @Test
    void recoverLoadPlan_rejectsNonDepartedFlight() {
        FlightDTO scheduled = departedFlight();
        scheduled.setStatus("SCHEDULED");
        when(flightGateway.getFlightById(flightId)).thenReturn(scheduled);

        assertEquals(HttpStatus.BAD_REQUEST.value(),
                statusOf(() -> command.recoverLoadPlan(flightId, "FLIGHT_PROBLEM", "fallo de motor")));

        verify(flightGateway, never()).updateFlightStatus(any(), any());
        verify(uldGateway, never()).recoverFlight(any());
    }

    @Test
    void recoverLoadPlan_returns404_whenFlightMissing() {
        when(flightGateway.getFlightById(flightId)).thenReturn(null);

        assertEquals(HttpStatus.NOT_FOUND.value(),
                statusOf(() -> command.recoverLoadPlan(flightId, "FLIGHT_PROBLEM", "fallo de motor")));
    }

    // ---------- recoverLoadPlan: camino feliz ----------

    @Test
    void recoverLoadPlan_revertsFlightMawbsAndUlds() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());

        UUID mawbId = UUID.randomUUID();
        MawbDTO departedMawb = new MawbDTO();
        departedMawb.setId(mawbId);
        departedMawb.setStatus("DISPATCHED");
        when(mawbGateway.getMawbsByFlight(flightId)).thenReturn(List.of(departedMawb));
        when(uldGateway.recoverFlight(flightId)).thenReturn(Map.of("recovered", 3));
        when(queryService.getByFlightId(flightId)).thenReturn(Optional.of(plan()));

        LoadPlanningDTO plan = command.recoverLoadPlan(flightId, "OPERATIONAL_DEVIATION",
                "desviacion de carga en rampa");

        assertNotNull(plan);
        assertEquals(flightId, plan.getFlightId());
        verify(flightGateway).updateFlightStatus(flightId, "SCHEDULED");
        verify(mawbGateway).updateMawbStatus(mawbId, "LOADED");
        verify(uldGateway).recoverFlight(flightId);
    }

    @Test
    void recoverLoadPlan_normalizesLowercaseExceptionType() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());
        when(mawbGateway.getMawbsByFlight(flightId)).thenReturn(List.of());
        when(uldGateway.recoverFlight(flightId)).thenReturn(Map.of("recovered", 0));
        when(queryService.getByFlightId(flightId)).thenReturn(Optional.of(plan()));

        LoadPlanningDTO plan = command.recoverLoadPlan(flightId, "flight_problem", "ruido en tren de aterrizaje");

        assertNotNull(plan);
        verify(flightGateway).updateFlightStatus(flightId, "SCHEDULED");
        verify(uldGateway).recoverFlight(flightId);
    }

    @Test
    void recoverLoadPlan_succeedsEvenWhenUldServiceFails() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());
        when(mawbGateway.getMawbsByFlight(flightId)).thenReturn(List.of());
        when(uldGateway.recoverFlight(flightId)).thenThrow(new RuntimeException("uld service down"));
        when(queryService.getByFlightId(flightId)).thenReturn(Optional.of(plan()));

        LoadPlanningDTO plan = command.recoverLoadPlan(flightId, "OTHER", "cierre parcial del aeropuerto");

        assertNotNull(plan);
        verify(flightGateway).updateFlightStatus(flightId, "SCHEDULED");
    }

    // ---------- closeLoadPlan: despacha los ULDs ----------

    @Test
    void closeLoadPlan_setsDepartedAndDispatchesUlds() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());
        when(uldGateway.getUlds(null, flightId)).thenReturn(List.of());
        when(uldGateway.dispatchFlight(flightId)).thenReturn(Map.of("dispatched", 2));
        when(queryService.getByFlightId(flightId)).thenReturn(Optional.of(plan()));

        LoadPlanningDTO plan = command.closeLoadPlan(flightId);

        assertNotNull(plan);
        verify(flightGateway).updateFlightStatus(flightId, "DEPARTED");
        verify(uldGateway).dispatchFlight(flightId);
        verify(flightEventPublisher).flightDeparted(any(), any(), any());
    }

    @Test
    void closeLoadPlan_survivesDispatchFailure() {
        when(flightGateway.getFlightById(flightId)).thenReturn(departedFlight());
        when(uldGateway.getUlds(null, flightId)).thenReturn(List.of());
        when(uldGateway.dispatchFlight(flightId)).thenThrow(new RuntimeException("network"));
        when(queryService.getByFlightId(flightId)).thenReturn(Optional.of(plan()));

        LoadPlanningDTO plan = command.closeLoadPlan(flightId);

        assertNotNull(plan);
        verify(flightGateway).updateFlightStatus(flightId, "DEPARTED");
    }

    @Test
    void closeLoadPlan_returns404_whenFlightMissing() {
        when(flightGateway.getFlightById(flightId)).thenReturn(null);

        assertEquals(HttpStatus.NOT_FOUND.value(),
                statusOf(() -> command.closeLoadPlan(flightId)));

        verify(uldGateway, never()).dispatchFlight(any());
    }
}