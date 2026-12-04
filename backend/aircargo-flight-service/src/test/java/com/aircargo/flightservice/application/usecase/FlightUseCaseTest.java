package com.aircargo.flightservice.application.query;

import com.aircargo.flightservice.application.dto.FlightDTO;
import com.aircargo.flightservice.domain.model.Flight;
import com.aircargo.flightservice.application.command.FlightCommandHandler;
import com.aircargo.flightservice.domain.repository.FlightRepository;
import com.aircargo.common.event.EventStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FlightUseCaseTest {

    @Mock
    private FlightRepository flightRepository;

    @Mock
    private EventStore eventStore;

    @InjectMocks
    private FlightQueryService queryService;

    private FlightCommandHandler commandHandler;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        commandHandler = new FlightCommandHandler(flightRepository, eventStore);
        queryService = new FlightQueryService(flightRepository);
    }

    private Flight sampleFlight() {
        Flight f = new Flight();
        f.setId(UUID.randomUUID());
        f.setFlightNumber("6R-501");
        f.setOrigin("SDQ");
        f.setDestination("MIA");
        f.setFlightDate(LocalDate.of(2026, 8, 20));
        f.setStatus("SCHEDULED");
        return f;
    }

    private FlightDTO dto(Flight f) {
        FlightDTO dto = new FlightDTO();
        dto.setId(f.getId());
        dto.setAirlineId(f.getAirlineId());
        dto.setFlightNumber(f.getFlightNumber());
        dto.setOrigin(f.getOrigin());
        dto.setDestination(f.getDestination());
        dto.setFlightDate(f.getFlightDate());
        dto.setStatus(f.getStatus());
        return dto;
    }

    @Test
    void getAll_filtersByAirlineIdOnly() {
        UUID airlineId = UUID.randomUUID();
        when(flightRepository.findByAirlineId(airlineId)).thenReturn(List.of(sampleFlight()));

        List<FlightDTO> result = queryService.getAll(airlineId, null, null, null);

        assertEquals(1, result.size());
        verify(flightRepository).findByAirlineId(airlineId);
        verify(flightRepository, never()).findAll();
    }

    @Test
    void getAll_returnsAll_whenNoFilters() {
        when(flightRepository.findAll()).thenReturn(List.of(sampleFlight(), sampleFlight()));

        List<FlightDTO> result = queryService.getAll(null, null, null, null);

        assertEquals(2, result.size());
        verify(flightRepository).findAll();
    }

    @Test
    void getAll_rejectsUnknownStatus() {
        UUID airlineId = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> queryService.getAll(airlineId, null, "NOPE", null));
        verify(flightRepository, never()).findByAirlineIdAndStatus(any(), anyString());
    }

    @Test
    void getById_mapsDomainModel() {
        Flight f = sampleFlight();
        when(flightRepository.findById(f.getId())).thenReturn(Optional.of(f));

        Optional<FlightDTO> result = queryService.getById(f.getId());

        assertTrue(result.isPresent());
        assertEquals(f.getFlightNumber(), result.get().getFlightNumber());
        assertEquals("SCHEDULED", result.get().getStatus());
    }

    @Test
    void create_savesAndReturns() {
        Flight f = sampleFlight();
        when(flightRepository.save(any(Flight.class))).thenReturn(f);

        FlightDTO result = commandHandler.create(dto(f));

        assertNotNull(result);
        assertEquals(f.getFlightNumber(), result.getFlightNumber());
        verify(flightRepository).save(any(Flight.class));
    }

    @Test
    void updateStatus_changesAndPersists() {
        Flight f = sampleFlight();
        when(flightRepository.findById(f.getId())).thenReturn(Optional.of(f));
        when(flightRepository.save(any(Flight.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<FlightDTO> result = commandHandler.updateStatus(f.getId(), "DEPARTED");

        assertTrue(result.isPresent());
        assertEquals("DEPARTED", result.get().getStatus());
    }

    @Test
    void updateStatus_rejectsUnknownStatus() {
        Flight f = sampleFlight();
        when(flightRepository.findById(f.getId())).thenReturn(Optional.of(f));

        assertThrows(IllegalArgumentException.class,
                () -> commandHandler.updateStatus(f.getId(), "NOT_A_STATUS"));
        verify(flightRepository, never()).save(any(Flight.class));
    }

    @Test
    void update_ignoresNullFieldsAndKeepsAirline() {
        Flight existing = sampleFlight();
        existing.setFlightNumber("OLD-100");
        UUID airlineId = UUID.randomUUID();
        existing.setAirlineId(airlineId);
        when(flightRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(flightRepository.save(any(Flight.class))).thenAnswer(inv -> inv.getArgument(0));

        FlightDTO patch = new FlightDTO();
        patch.setFlightNumber("NEW-200");
        Optional<FlightDTO> result = commandHandler.update(existing.getId(), patch);

        assertTrue(result.isPresent());
        assertEquals("NEW-200", result.get().getFlightNumber());
        assertEquals("SDQ", result.get().getOrigin());
        assertEquals(airlineId, result.get().getAirlineId());
    }

    @Test
    void update_reassignsAirline_whenProvided() {
        Flight existing = sampleFlight();
        UUID newAirline = UUID.randomUUID();
        when(flightRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(flightRepository.save(any(Flight.class))).thenAnswer(inv -> inv.getArgument(0));

        FlightDTO patch = new FlightDTO();
        patch.setAirlineId(newAirline);
        Optional<FlightDTO> result = commandHandler.update(existing.getId(), patch);

        assertTrue(result.isPresent());
        assertEquals(newAirline, result.get().getAirlineId());
    }

    @Test
    void getByAirlineIdAndFlightNumber_returnsFirstMatch() {
        Flight f = sampleFlight();
        UUID airlineId = UUID.randomUUID();
        when(flightRepository.findByAirlineIdAndFlightNumber(airlineId, "6R-501"))
                .thenReturn(List.of(f));

        Optional<FlightDTO> result = queryService.getByAirlineIdAndFlightNumber(airlineId, "6R-501");

        assertTrue(result.isPresent());
        assertEquals("6R-501", result.get().getFlightNumber());
    }

    @Test
    void delete_returnsFalse_whenNotExists() {
        UUID id = UUID.randomUUID();
        when(flightRepository.existsById(id)).thenReturn(false);

        assertFalse(commandHandler.delete(id));
        verify(flightRepository, never()).deleteById(any());
    }

    @Test
    void delete_returnsTrue_andDeletes_whenExists() {
        UUID id = UUID.randomUUID();
        when(flightRepository.existsById(id)).thenReturn(true);

        assertTrue(commandHandler.delete(id));
        verify(flightRepository).deleteById(id);
    }
}
