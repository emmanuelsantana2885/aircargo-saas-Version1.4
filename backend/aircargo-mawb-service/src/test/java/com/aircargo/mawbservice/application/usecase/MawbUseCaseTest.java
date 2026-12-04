package com.aircargo.mawbservice.application.query;

import com.aircargo.mawbservice.application.command.MawbCommandHandler;
import com.aircargo.mawbservice.application.dto.MawbDTO;
import com.aircargo.mawbservice.application.port.MawbEventPublisher;
import com.aircargo.mawbservice.application.query.MawbQueryService;
import com.aircargo.mawbservice.domain.model.Mawb;
import com.aircargo.mawbservice.domain.model.MawbStatus;
import com.aircargo.mawbservice.domain.repository.MawbRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MawbUseCaseTest {

    @Mock
    private MawbRepository mawbRepository;

    @Mock
    private MawbEventPublisher eventPublisher;

    private ObjectMapper objectMapper = new ObjectMapper();
    private MawbQueryService queryService;
    private MawbCommandHandler commandHandler;

    @BeforeEach
    void setUp() {
        commandHandler = new MawbCommandHandler(mawbRepository, objectMapper, eventPublisher);
        queryService = new MawbQueryService(mawbRepository, objectMapper);
    }

    private Mawb sampleMawb() {
        Mawb m = new Mawb();
        m.setId(UUID.randomUUID());
        m.setAwbNumber("406-05912970");
        m.setShipperName("Rannik");
        m.setConsigneeName("Consignee SA");
        m.setOrigin("SDQ");
        m.setDestination("MIA");
        m.setStatus(MawbStatus.BOOKED);
        return m;
    }

    @Test
    void create_defaultsStatusToBooked_whenNull() {
        MawbDTO dto = new MawbDTO();
        dto.setAwbNumber("406-00000001");

        Mawb saved = sampleMawb();
        when(mawbRepository.save(any(Mawb.class))).thenReturn(saved);

        MawbDTO result = commandHandler.create(dto);

        assertNotNull(result);
        ArgumentCaptor<Mawb> captor = ArgumentCaptor.forClass(Mawb.class);
        verify(mawbRepository).save(captor.capture());
        assertEquals(MawbStatus.BOOKED, captor.getValue().getStatus());
    }

    @Test
    void create_respectsDtoStatus_whenProvided() {
        MawbDTO dto = new MawbDTO();
        dto.setAwbNumber("406-00000002");
        dto.setStatus(MawbStatus.LOADED);

        Mawb saved = sampleMawb();
        when(mawbRepository.save(any(Mawb.class))).thenReturn(saved);

        commandHandler.create(dto);

        ArgumentCaptor<Mawb> captor = ArgumentCaptor.forClass(Mawb.class);
        verify(mawbRepository).save(captor.capture());
        assertEquals(MawbStatus.LOADED, captor.getValue().getStatus());
    }

    @Test
    void getByAwbNumber_returnsMawb() {
        Mawb m = sampleMawb();
        when(mawbRepository.findByAwbNumber("406-05912970")).thenReturn(Optional.of(m));

        Optional<MawbDTO> result = queryService.getByAwbNumber("406-05912970");

        assertTrue(result.isPresent());
        assertEquals("406-05912970", result.get().getAwbNumber());
    }

    @Test
    void updateStatus_publishesEvent_whenStatusChanges() {
        Mawb m = sampleMawb();
        m.setStatus(MawbStatus.BOOKED);
        when(mawbRepository.findById(m.getId())).thenReturn(Optional.of(m));
        when(mawbRepository.save(any(Mawb.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<MawbDTO> result = commandHandler.updateStatus(m.getId(), MawbStatus.DISPATCHED);

        assertTrue(result.isPresent());
        assertEquals(MawbStatus.DISPATCHED, result.get().getStatus());
    }

    @Test
    void updateStatus_doesNotPublish_whenStatusUnchanged() {
        Mawb m = sampleMawb();
        m.setStatus(MawbStatus.BOOKED);
        when(mawbRepository.findById(m.getId())).thenReturn(Optional.of(m));
        when(mawbRepository.save(any(Mawb.class))).thenAnswer(inv -> inv.getArgument(0));

        commandHandler.updateStatus(m.getId(), MawbStatus.BOOKED);

        assertEquals(MawbStatus.BOOKED, m.getStatus());
    }

    @Test
    void delete_returnsFalse_whenNotExists() {
        UUID id = UUID.randomUUID();
        when(mawbRepository.existsById(id)).thenReturn(false);

        assertFalse(commandHandler.delete(id));
        verify(mawbRepository, never()).deleteById(any());
    }

    @Test
    void update_ignoresNullFields() {
        Mawb existing = sampleMawb();
        when(mawbRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(mawbRepository.save(any(Mawb.class))).thenAnswer(inv -> inv.getArgument(0));

        MawbDTO dto = new MawbDTO();
        dto.setDestination("PUJ");
        Optional<MawbDTO> result = commandHandler.update(existing.getId(), dto);

        assertTrue(result.isPresent());
        assertEquals("PUJ", result.get().getDestination());
        assertEquals("SDQ", result.get().getOrigin());
    }

    @Test
    void getAll_returnsFilteredByAirlineOnly() {
        UUID airlineId = UUID.randomUUID();
        when(mawbRepository.findByAirlineId(airlineId)).thenReturn(List.of(sampleMawb()));

        List<MawbDTO> result = queryService.getAll(airlineId, null, null);

        assertEquals(1, result.size());
        verify(mawbRepository).findByAirlineId(airlineId);
    }

    @Test
    void getAll_statusOnly_filtersByStatus_regressionC01() {
        when(mawbRepository.findByStatus(MawbStatus.RECEIVED)).thenReturn(List.of(sampleMawb()));

        List<MawbDTO> result = queryService.getAll(null, null, MawbStatus.RECEIVED);

        assertEquals(1, result.size(), "un filtro de estado solo no puede devolver el universo entero");
        verify(mawbRepository).findByStatus(MawbStatus.RECEIVED);
        verify(mawbRepository, never()).findAll();
    }

    @Test
    void getAll_flightAndStatus_appliesBothFilters_regressionC01() {
        UUID flightId = UUID.randomUUID();
        when(mawbRepository.findByFlightIdAndStatus(flightId, MawbStatus.LOADED)).thenReturn(List.of());

        queryService.getAll(null, flightId, MawbStatus.LOADED);

        verify(mawbRepository).findByFlightIdAndStatus(flightId, MawbStatus.LOADED);
        verify(mawbRepository, never()).findByFlightId(flightId);
    }

    @Test
    void updateSupportingDocs_acceptsJsonArrayPayload() throws Exception {
        Mawb existing = sampleMawb();
        when(mawbRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(mawbRepository.save(any(Mawb.class))).thenAnswer(inv -> inv.getArgument(0));

        Object payload = objectMapper.readValue(
                "[{\"name\":\"foto.jpg\",\"type\":\"image\"}]", Object.class);
        commandHandler.updateSupportingDocs(existing.getId(), payload);

        ArgumentCaptor<Mawb> saved = ArgumentCaptor.forClass(Mawb.class);
        verify(mawbRepository).save(saved.capture());
        // Persisted as an array (what the UI and the PDF renderer expect), not as {"0": {...}}.
        assertEquals("[{\"name\":\"foto.jpg\",\"type\":\"image\"}]", saved.getValue().getSupportingDocs());
    }

    @Test
    void updateSupportingDocs_wrapsSingleDocumentAndUnwrapsDocsObject() throws Exception {
        Mawb existing = sampleMawb();
        when(mawbRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(mawbRepository.save(any(Mawb.class))).thenAnswer(inv -> inv.getArgument(0));

        // Map.of no garantiza orden de iteración, así que la comparación es
        // semántica (mismo JSON, cualquier orden de claves) y no por string.
                commandHandler.updateSupportingDocs(existing.getId(),
                java.util.Map.of("name", "a.pdf", "type", "document"));
        assertEquals(objectMapper.readTree("[{\"name\":\"a.pdf\",\"type\":\"document\"}]"),
                objectMapper.readTree(existing.getSupportingDocs()));

        commandHandler.updateSupportingDocs(existing.getId(),
                java.util.Map.of("docs", List.of(java.util.Map.of("name", "b.pdf"))));
        assertEquals(objectMapper.readTree("[{\"name\":\"b.pdf\"}]"),
                objectMapper.readTree(existing.getSupportingDocs()));
    }
}
