package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.command.ActiveSessionCommandHandler;
import com.aircargo.authservice.application.dto.ConnectedUserDTO;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Query side of the active-session CQRS split. Shares the in-memory state
 * owned by {@link ActiveSessionCommandHandler} and exposes read-only
 * operations (liveness, connected users, stale sessions).
 */
public class ActiveSessionQueryService {

    private final ActiveSessionCommandHandler commandHandler;

    public ActiveSessionQueryService(ActiveSessionCommandHandler commandHandler) {
        this.commandHandler = commandHandler;
    }

    /** Constructor de tests: crea su propio command handler con ventanas cortas. */
    public ActiveSessionQueryService(long livenessSeconds, long revokeTimeoutSeconds) {
        this.commandHandler = new ActiveSessionCommandHandler(livenessSeconds, revokeTimeoutSeconds);
    }

    public boolean isAlive(UUID userId) {
        return commandHandler.isAlive(userId);
    }

    public List<ConnectedUserDTO> getConnectedUsers() {
        return commandHandler.getConnectedUsers();
    }

    public List<UUID> staleUserIds() {
        return commandHandler.staleUserIds();
    }

    public Map<UUID, ActiveSessionCommandHandler.HeartbeatEntry> sessions() {
        return commandHandler.sessions();
    }

    /** Acceso al command handler subyacente (para mutaciones en callers mixtos). */
    public ActiveSessionCommandHandler commandHandler() {
        return commandHandler;
    }
}