package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.command.ActiveSessionCommandHandler;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActiveSessionCommandHandlerTest {

    @Test
    void heartbeat_mantieneLaSesionViva() {
        ActiveSessionCommandHandler tracker = new ActiveSessionCommandHandler(120, 300);
        UUID uid = UUID.randomUUID();
        tracker.recordHeartbeat(uid, "a@b.c", "A", "ADMIN", OffsetDateTime.now());
        assertTrue(tracker.isAlive(uid));
    }

    @Test
    void sinHeartbeat_laSesionNoEstaViva() {
        ActiveSessionCommandHandler tracker = new ActiveSessionCommandHandler(120, 300);
        assertFalse(tracker.isAlive(UUID.randomUUID()));
    }

    @Test
    void heartbeatViejo_laSesionExpira() throws InterruptedException {
        ActiveSessionCommandHandler tracker = new ActiveSessionCommandHandler(1, 300);
        UUID uid = UUID.randomUUID();
        tracker.recordHeartbeat(uid, "a@b.c", "A", "ADMIN", OffsetDateTime.now());
        Thread.sleep(1_200);
        assertFalse(tracker.isAlive(uid));
    }

    @Test
    void heartbeatFresco_reapareceEnLaListaDeConectados() {
        ActiveSessionCommandHandler tracker = new ActiveSessionCommandHandler(120, 300);
        UUID uid = UUID.randomUUID();
        tracker.recordHeartbeat(uid, "a@b.c", "A", "ADMIN", OffsetDateTime.now());
        assertTrue(tracker.getConnectedUsers().stream().anyMatch(c -> c.getUserId().equals(uid)));
    }

    @Test
    void navegadorCerrado_laSesionCaeEnStaleYPurgeLaElimina() throws InterruptedException {
        ActiveSessionCommandHandler tracker = new ActiveSessionCommandHandler(1, 1);
        UUID uid = UUID.randomUUID();
        tracker.recordHeartbeat(uid, "a@b.c", "A", "ADMIN", OffsetDateTime.now());
        Thread.sleep(1_600);

        List<UUID> stale = tracker.staleUserIds();
        assertEquals(List.of(uid), stale);

        List<UUID> removed = tracker.purgeStaleSessions();
        assertEquals(List.of(uid), removed);
        assertFalse(tracker.isAlive(uid));
        assertTrue(tracker.getConnectedUsers().isEmpty());
        assertTrue(tracker.staleUserIds().isEmpty());
    }
}