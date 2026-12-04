package com.aircargo.flightservice.infrastructure.config;

import com.aircargo.flightservice.application.usecase.AirlineUseCase;
import com.aircargo.flightservice.application.command.FlightCommandHandler;
import com.aircargo.flightservice.application.query.FlightQueryService;
import com.aircargo.flightservice.domain.repository.AirlineRepository;
import com.aircargo.flightservice.domain.repository.FlightRepository;
import com.aircargo.flightservice.infrastructure.persistence.AirlineJpaAdapter;
import com.aircargo.flightservice.infrastructure.persistence.DomainEventJpaAdapter;
import com.aircargo.flightservice.infrastructure.persistence.FlightJpaAdapter;
import com.aircargo.flightservice.infrastructure.persistence.repository.AirlineJpaRepository;
import com.aircargo.flightservice.infrastructure.persistence.repository.DomainEventJpaRepository;
import com.aircargo.flightservice.infrastructure.persistence.repository.FlightJpaRepository;
import com.aircargo.common.event.EventStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlightInfrastructureConfig {

    @Bean
    public FlightRepository flightRepository(FlightJpaRepository jpaRepository) {
        return new FlightJpaAdapter(jpaRepository);
    }

    @Bean
    public FlightQueryService flightQueryService(FlightRepository flightRepository) {
        return new FlightQueryService(flightRepository);
    }

    @Bean
    public EventStore eventStore(DomainEventJpaAdapter domainEventJpaAdapter) {
        return domainEventJpaAdapter;
    }

    @Bean
    public FlightCommandHandler flightCommandHandler(FlightRepository flightRepository,
                                                    EventStore eventStore) {
        return new FlightCommandHandler(flightRepository, eventStore);
    }

    @Bean
    public AirlineRepository airlineRepository(AirlineJpaRepository jpaRepository) {
        return new AirlineJpaAdapter(jpaRepository);
    }

    @Bean
    public AirlineUseCase airlineUseCase(AirlineRepository airlineRepository) {
        return new AirlineUseCase(airlineRepository);
    }
}
