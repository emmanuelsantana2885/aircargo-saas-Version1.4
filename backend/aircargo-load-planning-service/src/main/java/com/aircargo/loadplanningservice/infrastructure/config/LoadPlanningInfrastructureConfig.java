package com.aircargo.loadplanningservice.infrastructure.config;

import com.aircargo.loadplanningservice.application.command.LoadPlanningCommandHandler;
import com.aircargo.loadplanningservice.application.port.FlightEventPublisher;
import com.aircargo.loadplanningservice.application.port.FlightGateway;
import com.aircargo.loadplanningservice.application.port.MawbGateway;
import com.aircargo.loadplanningservice.application.port.UldGateway;
import com.aircargo.loadplanningservice.application.query.LoadPlanningQueryService;
import com.aircargo.loadplanningservice.infrastructure.service.WeightBalanceService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composición de la aplicación: une casos de uso (núcleo) con sus adaptadores de infraestructura. */
@Configuration
public class LoadPlanningInfrastructureConfig {

    @Bean
    public WeightBalanceService weightBalanceService() {
        return new WeightBalanceService();
    }

    @Bean
    public LoadPlanningQueryService loadPlanningQueryService(FlightGateway flightGateway,
                                                             UldGateway uldGateway,
                                                             MawbGateway mawbGateway,
                                                             WeightBalanceService weightBalanceService) {
        return new LoadPlanningQueryService(flightGateway, uldGateway, mawbGateway, weightBalanceService);
    }

    @Bean
    public LoadPlanningCommandHandler loadPlanningCommandHandler(FlightGateway flightGateway,
                                                                  UldGateway uldGateway,
                                                                  MawbGateway mawbGateway,
                                                                  FlightEventPublisher flightEventPublisher,
                                                                  WeightBalanceService weightBalanceService,
                                                                  LoadPlanningQueryService loadPlanningQueryService) {
        return new LoadPlanningCommandHandler(flightGateway, uldGateway, mawbGateway,
                flightEventPublisher, weightBalanceService, loadPlanningQueryService);
    }
}