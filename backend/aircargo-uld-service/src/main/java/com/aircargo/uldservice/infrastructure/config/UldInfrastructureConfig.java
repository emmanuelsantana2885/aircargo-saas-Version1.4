package com.aircargo.uldservice.infrastructure.config;

import com.aircargo.uldservice.application.port.MawbGateway;
import com.aircargo.uldservice.application.port.UldEventPublisher;
import com.aircargo.uldservice.application.usecase.ScanUseCase;
import com.aircargo.uldservice.application.usecase.UldAwbUseCase;
import com.aircargo.uldservice.application.usecase.UldTypeCatalogUseCase;
import com.aircargo.uldservice.application.usecase.UldTypeConfigUseCase;
import com.aircargo.uldservice.application.command.UldCommandHandler;
import com.aircargo.uldservice.application.query.UldQueryService;
import com.aircargo.uldservice.domain.repository.UldAwbRepository;
import com.aircargo.uldservice.domain.repository.UldFlightOperatorRepository;
import com.aircargo.uldservice.domain.repository.UldPieceRepository;
import com.aircargo.uldservice.domain.repository.UldRepository;
import com.aircargo.uldservice.domain.repository.UldTypeCatalogRepository;
import com.aircargo.uldservice.domain.repository.UldTypeConfigRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composición de la aplicación: une casos de uso (núcleo) con sus adaptadores de infraestructura. */
@Configuration
public class UldInfrastructureConfig {

    @Bean
    public UldQueryService uldQueryService(UldRepository uldRepository,
                                           UldAwbRepository uldAwbRepository,
                                           UldFlightOperatorRepository uldFlightOperatorRepository) {
        return new UldQueryService(uldRepository, uldAwbRepository, uldFlightOperatorRepository);
    }

    @Bean
    public UldCommandHandler uldCommandHandler(UldRepository uldRepository,
                                               UldAwbRepository uldAwbRepository,
                                               UldFlightOperatorRepository uldFlightOperatorRepository,
                                               MawbGateway mawbGateway,
                                               UldEventPublisher uldEventPublisher) {
        return new UldCommandHandler(uldRepository, uldAwbRepository, uldFlightOperatorRepository,
                mawbGateway, uldEventPublisher);
    }

    @Bean
    public UldAwbUseCase uldAwbUseCase(UldAwbRepository uldAwbRepository,
                                       UldRepository uldRepository,
                                       MawbGateway mawbGateway) {
        return new UldAwbUseCase(uldAwbRepository, uldRepository, mawbGateway);
    }

    @Bean
    public ScanUseCase scanUseCase(UldRepository uldRepository,
                                   UldAwbRepository uldAwbRepository,
                                   UldPieceRepository uldPieceRepository,
                                   MawbGateway mawbGateway) {
        return new ScanUseCase(uldRepository, uldAwbRepository, uldPieceRepository, mawbGateway);
    }

    @Bean
    public UldTypeConfigUseCase uldTypeConfigUseCase(UldTypeConfigRepository uldTypeConfigRepository) {
        return new UldTypeConfigUseCase(uldTypeConfigRepository);
    }

    @Bean
    public UldTypeCatalogUseCase uldTypeCatalogUseCase(UldTypeCatalogRepository uldTypeCatalogRepository) {
        return new UldTypeCatalogUseCase(uldTypeCatalogRepository);
    }
}
