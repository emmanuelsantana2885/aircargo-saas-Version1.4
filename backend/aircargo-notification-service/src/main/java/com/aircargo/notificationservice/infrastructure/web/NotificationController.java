package com.aircargo.notificationservice.infrastructure.web;

import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.notificationservice.application.dto.NotificationDTO;
import com.aircargo.notificationservice.application.command.NotificationCommandHandler;
import com.aircargo.notificationservice.application.query.NotificationQueryService;
import com.aircargo.notificationservice.infrastructure.config.NotificationStreamRegistry;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationQueryService queryService;
    private final NotificationCommandHandler commandHandler;
    private final NotificationStreamRegistry streamRegistry;

    public NotificationController(NotificationQueryService queryService,
                                  NotificationCommandHandler commandHandler,
                                  NotificationStreamRegistry streamRegistry) {
        this.queryService = queryService;
        this.commandHandler = commandHandler;
        this.streamRegistry = streamRegistry;
    }

    /** Stream SSE en tiempo real de las notificaciones del usuario autenticado. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal UserPrincipal principal) {
        return streamRegistry.register(principal.getUserIdAsUuid());
    }

    @GetMapping
    public ResponseEntity<List<NotificationDTO>> getNotifications(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
                queryService.getNotificationsByUserId(principal.getUserIdAsUuid()));
    }

    @GetMapping("/unread")
    public ResponseEntity<List<NotificationDTO>> getUnreadNotifications(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
                queryService.getUnreadNotificationsByUserId(principal.getUserIdAsUuid()));
    }

    @GetMapping("/unread/count")
    public ResponseEntity<Long> getUnreadCount(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
                queryService.getUnreadCount(principal.getUserIdAsUuid()));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<NotificationDTO> markAsRead(@PathVariable UUID id) {
        return ResponseEntity.ok(commandHandler.markAsRead(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotification(@PathVariable UUID id) {
        commandHandler.deleteNotification(id);
        return ResponseEntity.noContent().build();
    }
}