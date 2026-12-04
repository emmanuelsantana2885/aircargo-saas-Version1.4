package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.query.MfaPolicyQueryService;
import com.aircargo.authservice.domain.model.MfaPolicy;
import com.aircargo.authservice.domain.repository.MfaPolicyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Comandos de la política MFA (escritura). */
public class MfaPolicyCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(MfaPolicyCommandHandler.class);

    private final MfaPolicyRepository policyRepository;
    private final MfaPolicyQueryService queryService;

    public MfaPolicyCommandHandler(MfaPolicyRepository policyRepository,
                                  MfaPolicyQueryService queryService) {
        this.policyRepository = policyRepository;
        this.queryService = queryService;
    }

    /** Adelanta el epoch global (reinicio/actualización) → todo MFA previo caduca. */
    @Transactional
    public void resetNow() {
        MfaPolicy p = queryService.policy();
        p.setLastResetAt(OffsetDateTime.now(ZoneOffset.UTC));
        policyRepository.save(p);
        log.info("MFA policy epoch adelantado a {} — todos los MFA configurados antes de este instante caducan",
                p.getLastResetAt());
    }
}
