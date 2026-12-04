package com.aircargo.notificationservice.infrastructure.config;

import com.aircargo.notificationservice.application.command.NotificationCommandHandler;
import com.aircargo.notificationservice.application.query.NotificationQueryService;
import com.aircargo.notificationservice.domain.repository.NotificationRepository;
import com.aircargo.notificationservice.infrastructure.integration.EmailNotificationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationInfrastructureConfig {

    @Bean
    public EmailNotificationService emailNotificationService() {
        return new EmailNotificationService();
    }

    @Bean
    public NotificationQueryService notificationQueryService(NotificationRepository notificationRepository) {
        return new NotificationQueryService(notificationRepository);
    }

    @Bean
    public NotificationCommandHandler notificationCommandHandler(NotificationRepository notificationRepository,
                                                               NotificationStreamRegistry streamRegistry) {
        return new NotificationCommandHandler(notificationRepository, streamRegistry);
    }
}