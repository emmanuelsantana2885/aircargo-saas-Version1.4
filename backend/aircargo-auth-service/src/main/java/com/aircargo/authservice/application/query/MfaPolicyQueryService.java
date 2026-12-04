package com.aircargo.authservice.application.query;

import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.model.MfaPolicy;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import com.aircargo.authservice.domain.repository.MfaPolicyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Política de MFA (lado query): decide si un usuario debe (re)configurar su MFA.
 * Combina reinicio/actualización de la app y antigüedad máxima. Solo lectura +
 * sincronización idempotente del singleton (get-or-create), que se considera
 * parte de la consulta de estado.
 */
public class MfaPolicyQueryService {

    private static final Logger log = LoggerFactory.getLogger(MfaPolicyQueryService.class);

    /** Estado del enrolamiento MFA evaluado contra la política. */
    public enum MfaEligibility {
        /** MFA válido y al día — no requiere acción. */
        OK,
        /** Nunca se configuró MFA (o sin timestamp de enrolamiento). */
        REQUIRED,
        /** MFA configurado pero ANTES del último reinicio/actualización → re-enrolar. */
        RESET_REQUIRED,
        /** MFA configurado hace más de max_age_days → re-enrolar. */
        EXPIRED
    }

    private final MfaPolicyRepository policyRepository;
    private final AppUserRepository userRepository;
    private final int defaultMaxAgeDays;
    private final boolean defaultResetOnStartup;

    public MfaPolicyQueryService(MfaPolicyRepository policyRepository,
                                AppUserRepository userRepository,
                                int defaultMaxAgeDays,
                                boolean defaultResetOnStartup) {
        this.policyRepository = policyRepository;
        this.userRepository = userRepository;
        this.defaultMaxAgeDays = defaultMaxAgeDays;
        this.defaultResetOnStartup = defaultResetOnStartup;
    }

    /** Fila singleton (id=1), creada bajo demanda con defaults si no existe. */
    @Transactional
    public MfaPolicy policy() {
        return policyRepository.findById(1).map(existing -> {
            boolean changed = false;
            if (existing.getResetOnStartup() == null
                    || !existing.getResetOnStartup().equals(defaultResetOnStartup)) {
                existing.setResetOnStartup(defaultResetOnStartup);
                changed = true;
                log.info("MfaPolicy reset_on_startup sincronizado desde config: {}", defaultResetOnStartup);
            }
            if (existing.getMaxAgeDays() == null || existing.getMaxAgeDays() != defaultMaxAgeDays) {
                existing.setMaxAgeDays(defaultMaxAgeDays);
                changed = true;
                log.info("MfaPolicy max_age_days sincronizado desde config: {}", defaultMaxAgeDays);
            }
            if (changed) {
                policyRepository.save(existing);
            }
            return existing;
        }).orElseGet(() -> {
            MfaPolicy p = new MfaPolicy();
            p.setId(1);
            p.setLastResetAt(OffsetDateTime.now(ZoneOffset.UTC).minusDays(3650));
            p.setResetOnStartup(defaultResetOnStartup);
            p.setMaxAgeDays(defaultMaxAgeDays);
            policyRepository.save(p);
            log.info("MfaPolicy singleton creado con defaults (maxAgeDays={}, resetOnStartup={})",
                    defaultMaxAgeDays, defaultResetOnStartup);
            return p;
        });
    }

    public MfaEligibility evaluate(AppUser user) {
        if (user == null) return MfaEligibility.OK;
        if (!Boolean.TRUE.equals(user.getMfaEnabled()) || user.getMfaEnrolledAt() == null) {
            return MfaEligibility.REQUIRED;
        }
        MfaPolicy p = policy();
        OffsetDateTime enrolledAt = user.getMfaEnrolledAt();
        if (p.getLastResetAt() != null && enrolledAt.isBefore(p.getLastResetAt())) {
            return MfaEligibility.RESET_REQUIRED;
        }
        int maxAgeDays = p.getMaxAgeDays() != null ? p.getMaxAgeDays() : defaultMaxAgeDays;
        if (enrolledAt.isBefore(OffsetDateTime.now(ZoneOffset.UTC).minusDays(maxAgeDays))) {
            return MfaEligibility.EXPIRED;
        }
        return MfaEligibility.OK;
    }

    public boolean requiresReenrollment(AppUser user) {
        return evaluate(user) != MfaEligibility.OK;
    }

    public boolean isResetOnStartupEnabled() {
        return Boolean.TRUE.equals(policy().getResetOnStartup());
    }
}
