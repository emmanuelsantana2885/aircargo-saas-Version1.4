package com.aircargo.bookingservice.infrastructure.config;

import com.aircargo.bookingservice.application.port.BookingIntegrationPort;
import com.aircargo.bookingservice.application.command.BookingCommandHandler;
import com.aircargo.bookingservice.application.query.BookingQueryService;
import com.aircargo.bookingservice.domain.repository.BookingRepository;
import com.aircargo.bookingservice.infrastructure.persistence.BookingJpaAdapter;
import com.aircargo.bookingservice.infrastructure.persistence.repository.BookingJpaRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BookingInfrastructureConfig {

    @Bean
    public BookingRepository bookingRepository(BookingJpaRepository jpaRepository) {
        return new BookingJpaAdapter(jpaRepository);
    }

    @Bean
    public BookingQueryService bookingQueryService(BookingRepository bookingRepository) {
        return new BookingQueryService(bookingRepository);
    }

    @Bean
    public BookingCommandHandler bookingCommandHandler(BookingRepository bookingRepository,
                                                       BookingIntegrationPort integrationPort) {
        return new BookingCommandHandler(bookingRepository, integrationPort);
    }
}
