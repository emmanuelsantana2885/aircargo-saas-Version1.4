package com.aircargo.uldservice.infrastructure.web;

import com.aircargo.common.idempotency.JdbcIdempotencyService;
import com.aircargo.common.idempotency.StoredResponse;
import com.aircargo.uldservice.application.command.UldCommandHandler;
import com.aircargo.uldservice.application.dto.UldDTO;
import com.aircargo.uldservice.application.query.UldQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.*;

class UldControllerIdempotencyTest {

    private final UldQueryService queryService = mock(UldQueryService.class);
    private final UldCommandHandler commandHandler = mock(UldCommandHandler.class);
    private final JdbcIdempotencyService idempotencyService = mock(JdbcIdempotencyService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final UldController controller = new UldController(
            queryService, commandHandler, idempotencyService, objectMapper);

    @Test
    void duplicateCreateReturnsStoredResponseWithoutCreatingAnotherUld() throws Exception {
        String key = "mobile-create-uld-1";
        UldDTO created = new UldDTO();
        created.setId(UUID.randomUUID());
        created.setUldNumber("AAD12345UP");
        String serialized = objectMapper.writeValueAsString(created);
        when(idempotencyService.replay(key)).thenReturn(
                Optional.empty(), Optional.of(new StoredResponse(HttpStatus.CREATED.value(), serialized)));
        when(idempotencyService.claim(key, "ulds/create")).thenReturn(true);
        when(commandHandler.create(created)).thenReturn(created);

        ResponseEntity<?> first = controller.create(created, null, null, key);
        ResponseEntity<?> retry = controller.create(created, null, null, key);

        assertEquals(HttpStatus.CREATED, first.getStatusCode());
        assertEquals(HttpStatus.CREATED, retry.getStatusCode());
        assertInstanceOf(String.class, retry.getBody());
        assertEquals(serialized, retry.getBody());
        verify(commandHandler, times(1)).create(created);
        verify(idempotencyService).complete(key, HttpStatus.CREATED.value(), serialized);
    }

    @Test
    void concurrentCreateWithSameKeyReturnsConflict() {
        String key = "mobile-create-uld-2";
        UldDTO dto = new UldDTO();
        when(idempotencyService.replay(key)).thenReturn(Optional.empty());
        when(idempotencyService.claim(key, "ulds/create")).thenReturn(false);

        ResponseEntity<?> response = controller.create(dto, null, null, key);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        verifyNoInteractions(commandHandler);
    }
}