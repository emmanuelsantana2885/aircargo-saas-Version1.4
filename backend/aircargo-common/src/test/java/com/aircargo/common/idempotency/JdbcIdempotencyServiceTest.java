package com.aircargo.common.idempotency;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SuppressWarnings({"unchecked", "rawtypes"})
class JdbcIdempotencyServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final JdbcIdempotencyService service =
            new JdbcIdempotencyService(jdbc, "warehouse.idempotency_record");

    @Test
    void normalize_trimsAndRejectsBlank() {
        assertNull(JdbcIdempotencyService.normalize(null));
        assertNull(JdbcIdempotencyService.normalize("   "));
        assertEquals("abc-123", JdbcIdempotencyService.normalize("  abc-123  "));
        String longKey = "x".repeat(200);
        assertEquals(120, JdbcIdempotencyService.normalize(longKey).length());
    }

    @Test
    void tableNameIsValidated() {
        assertThrows(IllegalArgumentException.class,
                () -> new JdbcIdempotencyService(jdbc, "warehouse.idempotency_record; DROP TABLE x"));
        assertThrows(IllegalArgumentException.class,
                () -> new JdbcIdempotencyService(jdbc, "sin_esquema"));
    }

    @Test
    void replay_returnsStoredResponse() {
        when(jdbc.query(anyString(), any(ResultSetExtractor.class), any()))
                .thenReturn(Optional.of(new StoredResponse(201, "{\"id\":\"1\"}")));

        Optional<StoredResponse> stored = service.replay("k1");

        assertTrue(stored.isPresent());
        assertEquals(201, stored.get().status());
        assertEquals("{\"id\":\"1\"}", stored.get().body());
    }

    @Test
    void replay_withoutKeyDoesNothing() {
        assertTrue(service.replay(null).isEmpty());
        verifyNoInteractions(jdbc);
    }

    @Test
    void claim_winsWhenInsertSucceeds() {
        when(jdbc.update(anyString(), anyString(), anyString())).thenReturn(1);

        assertTrue(service.claim("k1", "warehouse/receipts/emit"));
    }

    @Test
    void claim_losesWhenAnotherRequestHasTheKey() {
        when(jdbc.update(anyString(), anyString(), anyString())).thenReturn(0);

        assertFalse(service.claim("k1", "warehouse/receipts/emit"),
                "un segundo request con la misma clave no debe ejecutar la operación");
    }

    @Test
    void claim_toleratesDuplicateKeyExceptionAsConflict() {
        when(jdbc.update(anyString(), anyString(), anyString())).thenThrow(new DuplicateKeyException("duplicada"));

        assertFalse(service.claim("k1", "scan/piece"));
    }

    @Test
    void claim_purgesRecordsAfterSevenDayOfflineRetryWindow() {
        when(jdbc.update(anyString(), anyString(), anyString())).thenReturn(1);

        service.claim("k1", "scan/piece");

        verify(jdbc).update(argThat((String sql) -> sql.contains("interval '7 days'")));
    }

    @Test
    void complete_storesStatusAndBody() {
        service.complete("k1", 201, "{\"id\":\"1\"}");

        verify(jdbc).update(anyString(), eq(201), eq("{\"id\":\"1\"}"), eq("k1"));
    }

    @Test
    void release_onlyDeletesUnfinishedClaims() {
        service.release("k1");

        verify(jdbc).update(argThat(sql -> sql.contains("DELETE") && sql.contains("response_status IS NULL")),
                eq("k1"));
    }
}
