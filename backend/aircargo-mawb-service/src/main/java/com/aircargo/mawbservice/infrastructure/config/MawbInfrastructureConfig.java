package com.aircargo.mawbservice.infrastructure.config;

import com.aircargo.mawbservice.application.command.MawbCommandHandler;
import com.aircargo.mawbservice.application.query.MawbQueryService;
import com.aircargo.mawbservice.application.usecase.DuaRecordUseCase;
import com.aircargo.mawbservice.application.usecase.HawbUseCase;
import com.aircargo.mawbservice.application.usecase.LabelTemplateUseCase;
import com.aircargo.mawbservice.domain.repository.DuaRecordRepository;
import com.aircargo.mawbservice.domain.repository.HawbRepository;
import com.aircargo.mawbservice.domain.repository.LabelTemplateRepository;
import com.aircargo.mawbservice.domain.repository.MawbRepository;
import com.aircargo.mawbservice.infrastructure.document.MawbLabelService;
import com.aircargo.mawbservice.application.port.MawbEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MawbInfrastructureConfig {

    @Bean
    public MawbQueryService mawbQueryService(MawbRepository mawbRepository,
                                              com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        return new MawbQueryService(mawbRepository, objectMapper);
    }

    @Bean
    public MawbCommandHandler mawbCommandHandler(MawbRepository mawbRepository,
                                                  com.fasterxml.jackson.databind.ObjectMapper objectMapper,
                                                  MawbEventPublisher mawbEventPublisher) {
        return new MawbCommandHandler(mawbRepository, objectMapper, mawbEventPublisher);
    }

    @Bean
    public HawbUseCase hawbUseCase(HawbRepository hawbRepository, MawbRepository mawbRepository) {
        return new HawbUseCase(hawbRepository, mawbRepository);
    }

    @Bean
    public DuaRecordUseCase duaRecordUseCase(DuaRecordRepository duaRecordRepository, MawbRepository mawbRepository) {
        return new DuaRecordUseCase(duaRecordRepository, mawbRepository);
    }

    @Bean
    public LabelTemplateUseCase labelTemplateUseCase(LabelTemplateRepository labelTemplateRepository) {
        return new LabelTemplateUseCase(labelTemplateRepository);
    }

    @Bean
    public MawbLabelService mawbLabelService(MawbRepository mawbRepository,
                                             LabelTemplateUseCase labelTemplateUseCase,
                                             com.aircargo.common.label.LabelRenderer labelRenderer) {
        return new MawbLabelService(mawbRepository, labelTemplateUseCase, labelRenderer);
    }
}