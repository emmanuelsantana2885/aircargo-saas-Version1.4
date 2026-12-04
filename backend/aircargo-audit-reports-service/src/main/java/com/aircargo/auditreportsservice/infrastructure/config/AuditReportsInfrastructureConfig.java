package com.aircargo.auditreportsservice.infrastructure.config;

import com.aircargo.auditreportsservice.application.usecase.BiQueryService;
import com.aircargo.auditreportsservice.application.usecase.ExportQueryService;
import com.aircargo.auditreportsservice.domain.repository.AirlineRepository;
import com.aircargo.auditreportsservice.domain.repository.AppUserRepository;
import com.aircargo.auditreportsservice.domain.repository.AuditLogRepository;
import com.aircargo.auditreportsservice.domain.repository.BookingRepository;
import com.aircargo.auditreportsservice.domain.repository.DuaRecordRepository;
import com.aircargo.auditreportsservice.domain.repository.FlightRepository;
import com.aircargo.auditreportsservice.domain.repository.HawbRepository;
import com.aircargo.auditreportsservice.domain.repository.MawbRepository;
import com.aircargo.auditreportsservice.domain.repository.UldAwbRepository;
import com.aircargo.auditreportsservice.domain.repository.UldRepository;
import com.aircargo.auditreportsservice.domain.repository.WarehouseReceiptRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditReportsInfrastructureConfig {

    @Bean
    public BiQueryService biUseCase(FlightRepository flightRepository,
                               BookingRepository bookingRepository,
                               MawbRepository mawbRepository,
                               UldRepository uldRepository,
                               UldAwbRepository uldAwbRepository,
                               WarehouseReceiptRepository receiptRepository,
                               DuaRecordRepository duaRecordRepository,
                               AirlineRepository airlineRepository) {
        return new BiQueryService(flightRepository, bookingRepository, mawbRepository,
                uldRepository, uldAwbRepository, receiptRepository,
                duaRecordRepository, airlineRepository);
    }

    @Bean
    public ExportQueryService exportUseCase(MawbRepository mawbRepository,
                                      BookingRepository bookingRepository,
                                      WarehouseReceiptRepository receiptRepository,
                                      FlightRepository flightRepository,
                                      UldRepository uldRepository,
                                      HawbRepository hawbRepository,
                                      AuditLogRepository auditLogRepository,
                                      AppUserRepository appUserRepository) {
        return new ExportQueryService(mawbRepository, bookingRepository, receiptRepository,
                flightRepository, uldRepository, hawbRepository,
                auditLogRepository, appUserRepository);
    }
}
