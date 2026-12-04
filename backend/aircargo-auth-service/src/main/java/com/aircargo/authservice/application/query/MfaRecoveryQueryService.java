package com.aircargo.authservice.application.query;

import com.aircargo.authservice.infrastructure.integration.MailService;

/** Consultas de recuperación MFA (lectura). */
public class MfaRecoveryQueryService {

    private final MailService mailService;

    public MfaRecoveryQueryService(MailService mailService) {
        this.mailService = mailService;
    }

    public boolean isDeliveryAvailable() {
        return mailService.isDeliveryAvailable();
    }
}
