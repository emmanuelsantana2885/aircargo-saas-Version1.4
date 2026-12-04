package com.aircargo.bookingservice.application.query;

import com.aircargo.bookingservice.application.command.BookingCommandHandler;
import com.aircargo.bookingservice.application.dto.BookingDTO;
import com.aircargo.bookingservice.application.port.BookingIntegrationPort;
import com.aircargo.bookingservice.domain.model.Booking;
import com.aircargo.bookingservice.domain.repository.BookingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingQueryAndCommandTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private BookingIntegrationPort integrationPort;

    private BookingQueryService queryService;
    private BookingCommandHandler commandHandler;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        queryService = new BookingQueryService(bookingRepository);
        commandHandler = new BookingCommandHandler(bookingRepository, integrationPort);
    }

    private Booking sampleBooking() {
        Booking b = new Booking();
        b.setId(UUID.randomUUID());
        b.setClientName("Rannik Cargo");
        b.setFlightId(UUID.randomUUID());
        return b;
    }

    @Test
    void create_derivesAirlineFromFlight_whenMissing() {
        UUID flightId = UUID.randomUUID();
        UUID airlineId = UUID.randomUUID();
        when(integrationPort.flightInfo(flightId))
                .thenReturn(new BookingIntegrationPort.FlightInfo(airlineId, "SDQ", "MIA"));

        BookingDTO dto = new BookingDTO();
        dto.setClientName("Rannik Cargo");
        dto.setFlightId(flightId);

        Booking saved = sampleBooking();
        saved.setAirlineId(airlineId);
        when(bookingRepository.save(any(Booking.class))).thenReturn(saved);

        BookingDTO result = commandHandler.create(dto);

        assertNotNull(result);
        ArgumentCaptor<Booking> captor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(captor.capture());
        assertEquals(airlineId, captor.getValue().getAirlineId());
    }

    @Test
    void create_doesNotFail_whenFlightServiceUnavailable() {
        UUID flightId = UUID.randomUUID();
        when(integrationPort.flightInfo(flightId)).thenReturn(null);

        BookingDTO dto = new BookingDTO();
        dto.setClientName("X");
        dto.setFlightId(flightId);

        when(bookingRepository.save(any(Booking.class))).thenReturn(sampleBooking());

        assertDoesNotThrow(() -> commandHandler.create(dto));
    }

    @Test
    void update_capsFulfillmentPctAt9999_9999() {
        Booking existing = sampleBooking();
        when(bookingRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingDTO dto = new BookingDTO();
        dto.setFulfillmentPct(BigDecimal.valueOf(12000.0000));

        Optional<BookingDTO> result = commandHandler.update(existing.getId(), dto);

        assertTrue(result.isPresent());
        assertEquals(0, result.get().getFulfillmentPct().compareTo(BigDecimal.valueOf(9999.9999)));
    }

    @Test
    void updateAwb_setsAwbAndPublishesEvent() {
        Booking existing = sampleBooking();
        when(bookingRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<BookingDTO> result = commandHandler.updateAwb(existing.getId(), "406-05912970");

        assertTrue(result.isPresent());
        assertEquals("406-05912970", result.get().getAwbNumber());
        verify(integrationPort).publishAwbUpdated(existing.getId(), "406-05912970", existing.getFlightId());
    }

    @Test
    void updateAwb_linksMawbReturnedBySync() {
        Booking existing = sampleBooking();
        UUID mawbId = UUID.randomUUID();
        when(bookingRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        when(integrationPort.syncMawb(any())).thenReturn(mawbId);

        Optional<BookingDTO> result = commandHandler.updateAwb(existing.getId(), "406-05912970");

        assertTrue(result.isPresent());
        assertEquals(mawbId, result.get().getMawbId());
        verify(bookingRepository, times(2)).save(any(Booking.class));
    }

    @Test
    void update_publishesAwbEvent_onlyWhenAwbChanges() {
        Booking existing = sampleBooking();
        when(bookingRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingDTO dto = new BookingDTO();
        dto.setClientName("Solo nombre");
        commandHandler.update(existing.getId(), dto);

        verify(integrationPort, never()).publishAwbUpdated(any(), any(), any());
    }

    @Test
    void findByMawbId_returnsFirstBooking() {
        Booking b = sampleBooking();
        UUID mawbId = UUID.randomUUID();
        when(bookingRepository.findByMawbId(mawbId)).thenReturn(List.of(b));

        Optional<BookingDTO> result = queryService.findByMawbId(mawbId);

        assertTrue(result.isPresent());
        assertEquals(b.getClientName(), result.get().getClientName());
    }

    @Test
    void delete_returnsFalse_whenNotExists() {
        UUID id = UUID.randomUUID();
        when(bookingRepository.existsById(id)).thenReturn(false);

        assertFalse(commandHandler.delete(id));
        verify(bookingRepository, never()).deleteById(id);
    }

    @Test
    void getAll_filtersByFlight() {
        UUID flightId = UUID.randomUUID();
        when(bookingRepository.findByFlightId(flightId)).thenReturn(List.of(sampleBooking()));

        List<BookingDTO> result = queryService.getAll(null, flightId);

        assertEquals(1, result.size());
        verify(bookingRepository).findByFlightId(eq(flightId));
        verify(bookingRepository, never()).findAll();
    }
}
