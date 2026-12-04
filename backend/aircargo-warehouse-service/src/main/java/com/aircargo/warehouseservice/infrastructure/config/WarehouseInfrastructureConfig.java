package com.aircargo.warehouseservice.infrastructure.config;

import com.aircargo.feign.client.MawbClient;
import com.aircargo.warehouseservice.application.port.MawbNumberPort;
import com.aircargo.warehouseservice.application.port.ReceiptDocumentPort;
import com.aircargo.warehouseservice.application.port.ReceiptEventPublisher;
import com.aircargo.warehouseservice.application.service.CalcParamsResolver;
import com.aircargo.warehouseservice.application.usecase.ReceiptCalcConfigUseCase;
import com.aircargo.warehouseservice.application.usecase.ReceiptFormConfigUseCase;
import com.aircargo.warehouseservice.application.usecase.ReceiptListingUseCase;
import com.aircargo.warehouseservice.application.command.WarehouseReceiptCommandHandler;
import com.aircargo.warehouseservice.application.query.WarehouseReceiptQueryService;
import com.aircargo.warehouseservice.domain.repository.ReceiptCalcConfigRepository;
import com.aircargo.warehouseservice.domain.repository.ReceiptFormConfigRepository;
import com.aircargo.warehouseservice.domain.repository.ReceiptPieceRepository;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import com.aircargo.warehouseservice.infrastructure.document.PdfGenerationService;
import com.aircargo.warehouseservice.infrastructure.document.ReceiptDocumentAdapter;
import com.aircargo.warehouseservice.infrastructure.document.ReceiptEvidenceRenderer;
import com.aircargo.warehouseservice.infrastructure.document.ReceiptExportService;
import com.aircargo.warehouseservice.infrastructure.document.ReceiptFullPdfService;
import com.aircargo.warehouseservice.infrastructure.integration.MawbNumberResolver;
import com.aircargo.warehouseservice.infrastructure.integration.ReceiptCreatedAmqpPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/** Composición de la aplicación: une casos de uso (núcleo) con sus adaptadores de infraestructura. */
@Configuration
public class WarehouseInfrastructureConfig {

    @Bean
    public MawbNumberPort mawbNumberPort(MawbClient mawbClient, JdbcTemplate jdbcTemplate) {
        return new MawbNumberResolver(mawbClient, jdbcTemplate);
    }

    @Bean
    public ReceiptEventPublisher receiptEventPublisher(RabbitTemplate rabbitTemplate) {
        return new ReceiptCreatedAmqpPublisher(rabbitTemplate);
    }

    @Bean
    public ReceiptEvidenceRenderer receiptEvidenceRenderer(WarehouseReceiptRepository receiptRepository,
                                                           ReceiptPieceRepository pieceRepository,
                                                           PdfGenerationService pdfGenerationService,
                                                           ObjectMapper objectMapper,
                                                           MawbClient mawbClient) {
        return new ReceiptEvidenceRenderer(receiptRepository, pieceRepository, pdfGenerationService,
                objectMapper, mawbClient);
    }

    @Bean
    public ReceiptDocumentPort receiptDocumentPort(WarehouseReceiptRepository receiptRepository,
                                                   ReceiptExportService receiptExportService,
                                                   ReceiptFullPdfService receiptFullPdfService,
                                                   ReceiptEvidenceRenderer receiptEvidenceRenderer) {
        return new ReceiptDocumentAdapter(receiptRepository, receiptExportService, receiptFullPdfService,
                receiptEvidenceRenderer);
    }

    @Bean
    public CalcParamsResolver calcParamsResolver(ReceiptCalcConfigRepository receiptCalcConfigRepository) {
        return new CalcParamsResolver(receiptCalcConfigRepository);
    }

    @Bean
    public WarehouseReceiptCommandHandler warehouseReceiptCommand(WarehouseReceiptRepository receiptRepository,
                                                                   ReceiptPieceRepository pieceRepository,
                                                                   MawbNumberPort mawbNumberPort,
                                                                   ReceiptEventPublisher receiptEventPublisher,
                                                                   ReceiptDocumentPort receiptDocumentPort,
                                                                   CalcParamsResolver calcParamsResolver) {
        return new WarehouseReceiptCommandHandler(receiptRepository, pieceRepository, mawbNumberPort,
                receiptEventPublisher, receiptDocumentPort, calcParamsResolver);
    }

    @Bean
    public WarehouseReceiptQueryService warehouseReceiptQuery(WarehouseReceiptRepository receiptRepository,
                                                              ReceiptPieceRepository pieceRepository,
                                                              ReceiptDocumentPort receiptDocumentPort) {
        return new WarehouseReceiptQueryService(receiptRepository, pieceRepository, receiptDocumentPort);
    }

    @Bean
    public ReceiptListingUseCase receiptListingUseCase(WarehouseReceiptRepository receiptRepository) {
        return new ReceiptListingUseCase(receiptRepository);
    }

    @Bean
    public ReceiptCalcConfigUseCase receiptCalcConfigUseCase(ReceiptCalcConfigRepository receiptCalcConfigRepository,
                                                             CalcParamsResolver calcParamsResolver) {
        return new ReceiptCalcConfigUseCase(receiptCalcConfigRepository, calcParamsResolver);
    }

    @Bean
    public ReceiptFormConfigUseCase receiptFormConfigUseCase(ReceiptFormConfigRepository receiptFormConfigRepository) {
        return new ReceiptFormConfigUseCase(receiptFormConfigRepository);
    }
}
