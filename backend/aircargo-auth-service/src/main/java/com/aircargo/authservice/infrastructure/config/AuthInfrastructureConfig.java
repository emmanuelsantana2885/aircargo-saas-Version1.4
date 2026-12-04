package com.aircargo.authservice.infrastructure.config;

import com.aircargo.authservice.infrastructure.integration.MailService;
import com.aircargo.authservice.infrastructure.integration.UserStateRedisService;
import com.aircargo.authservice.infrastructure.persistence.AppUserJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.DomainEventJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.AuditEventJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.AuditLogJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.BackupConfigJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.BackupHistoryJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.MfaPolicyJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.MfaRecoveryCodeJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.PasswordResetTokenJpaAdapter;
import com.aircargo.authservice.infrastructure.persistence.SiteJpaAdapter;

import com.aircargo.authservice.application.command.AppUserCommandHandler;
import com.aircargo.authservice.application.command.ChangePasswordCommandHandler;
import com.aircargo.authservice.application.command.CommodityTypeCommandHandler;
import com.aircargo.authservice.application.command.LoginCommandHandler;
import com.aircargo.authservice.application.command.RolePermissionCommandHandler;
import com.aircargo.authservice.application.command.SetPasswordCommandHandler;
import com.aircargo.authservice.application.command.SiteCommandHandler;
import com.aircargo.authservice.application.query.AuditQueryService;
import com.aircargo.authservice.application.query.CommodityTypeQueryService;
import com.aircargo.authservice.application.query.RolePermissionQueryService;
import com.aircargo.authservice.application.query.SiteQueryService;
import com.aircargo.authservice.application.query.UserQueryService;
import com.aircargo.authservice.application.service.AuditEventStore;
import com.aircargo.authservice.application.command.ActiveSessionCommandHandler;
import com.aircargo.authservice.application.query.ActiveSessionQueryService;
import com.aircargo.authservice.application.command.AuthSessionCommandHandler;
import com.aircargo.authservice.application.service.AuditService;
import com.aircargo.authservice.application.command.BackupConfigCommandHandler;
import com.aircargo.authservice.application.query.BackupConfigQueryService;
import com.aircargo.authservice.application.command.MfaPolicyCommandHandler;
import com.aircargo.authservice.application.query.MfaPolicyQueryService;
import com.aircargo.authservice.application.command.MfaRecoveryCommandHandler;
import com.aircargo.authservice.application.query.MfaRecoveryQueryService;
import com.aircargo.authservice.application.command.MfaCommandHandler;
import com.aircargo.authservice.application.query.MfaQueryService;
import com.aircargo.authservice.application.command.PasswordResetCommandHandler;
import com.aircargo.authservice.application.query.PasswordResetQueryService;
import com.aircargo.authservice.application.query.PermissionQueryService;
import com.aircargo.authservice.application.service.TokenRevocationService;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import com.aircargo.authservice.domain.repository.AuditEventRepository;
import com.aircargo.authservice.domain.repository.AuditLogRepository;
import com.aircargo.authservice.domain.repository.BackupConfigRepository;
import com.aircargo.authservice.domain.repository.BackupHistoryRepository;
import com.aircargo.authservice.domain.repository.CommodityTypeRepository;
import com.aircargo.authservice.domain.repository.MfaPolicyRepository;
import com.aircargo.authservice.domain.repository.MfaRecoveryCodeRepository;
import com.aircargo.authservice.domain.repository.PasswordResetTokenRepository;
import com.aircargo.authservice.domain.repository.RolePermissionRepository;
import com.aircargo.authservice.domain.repository.SiteRepository;
import com.aircargo.authservice.domain.repository.ViewPermissionRepository;
import com.aircargo.common.auth.JwtUtil;
import com.aircargo.common.event.EventStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Cableado de la capa de aplicación (arquitectura hexagonal).
 *
 * <p>Los casos de uso no llevan anotaciones de Spring: se declaran aquí y
 * reciben sus puertos por constructor. Los adaptadores
 * ({@code *JpaAdapter}) son los que implementan esos puertos sobre JPA.</p>
 */
@Configuration
public class AuthInfrastructureConfig {

    @Bean
    public AuditEventStore auditEventStore(AuditEventRepository auditEventRepository) {
        return new AuditEventStore(auditEventRepository);
    }

    @Bean
    public EventStore eventStore(DomainEventJpaAdapter domainEventJpaAdapter) {
        return domainEventJpaAdapter;
    }

    @Bean
    public AuditQueryService auditQueryService(AuditEventRepository auditEventRepository,
                                               AuditLogRepository auditLogRepository) {
        return new AuditQueryService(auditEventRepository, auditLogRepository);
    }

    @Bean
    public UserQueryService userQueryService(AppUserRepository appUserRepository) {
        return new UserQueryService(appUserRepository);
    }

    @Bean
    public SiteQueryService siteQueryService(SiteRepository siteRepository) {
        return new SiteQueryService(siteRepository);
    }

    @Bean
    public CommodityTypeQueryService commodityTypeQueryService(CommodityTypeRepository commodityTypeRepository) {
        return new CommodityTypeQueryService(commodityTypeRepository);
    }

    @Bean
    public RolePermissionQueryService rolePermissionQueryService(RolePermissionRepository rolePermissionRepository,
                                                                ViewPermissionRepository viewPermissionRepository) {
        return new RolePermissionQueryService(rolePermissionRepository, viewPermissionRepository);
    }

    @Bean
    public AppUserCommandHandler appUserCommandHandler(AppUserRepository appUserRepository,
                                                        SiteRepository siteRepository,
                                                        UserStateRedisService statePublisher,
                                                        EventStore eventStore) {
        return new AppUserCommandHandler(appUserRepository, siteRepository, statePublisher, eventStore);
    }

    @Bean
    public SiteCommandHandler siteCommandHandler(SiteRepository siteRepository) {
        return new SiteCommandHandler(siteRepository);
    }

    @Bean
    public CommodityTypeCommandHandler commodityTypeCommandHandler(CommodityTypeRepository commodityTypeRepository) {
        return new CommodityTypeCommandHandler(commodityTypeRepository);
    }

    @Bean
    public RolePermissionCommandHandler rolePermissionCommandHandler(RolePermissionRepository rolePermissionRepository,
                                                                    ViewPermissionRepository viewPermissionRepository) {
        return new RolePermissionCommandHandler(rolePermissionRepository, viewPermissionRepository);
    }

    @Bean
    public TokenRevocationService tokenRevocationService(AppUserRepository appUserRepository,
                                                        UserStateRedisService statePublisher) {
        return new TokenRevocationService(appUserRepository, statePublisher);
    }

    @Bean
    public AuditService auditService(AuditEventStore auditEventStore) {
        return new AuditService(auditEventStore);
    }

    @Bean
    public ActiveSessionCommandHandler activeSessionCommandHandler() {
        return new ActiveSessionCommandHandler();
    }

    @Bean
    public ActiveSessionQueryService activeSessionQueryService(ActiveSessionCommandHandler commandHandler) {
        return new ActiveSessionQueryService(commandHandler);
    }

    @Bean
    public AuthSessionCommandHandler authSessionCommandHandler(com.aircargo.authservice.domain.repository.AuthSessionRepository authSessionRepository,
                                                             JwtUtil jwtUtil,
                                                             TokenRevocationService tokenRevocationService,
                                                             AuditService auditService) {
        return new AuthSessionCommandHandler(authSessionRepository, jwtUtil, tokenRevocationService, auditService);
    }

    @Bean
    public PermissionQueryService permissionService() {
        return new PermissionQueryService();
    }

    @Bean
    public MfaCommandHandler mfaCommandHandler(AppUserRepository appUserRepository,
                                               TokenRevocationService tokenRevocationService) {
        return new MfaCommandHandler(appUserRepository, tokenRevocationService);
    }

    @Bean
    public MfaQueryService mfaQueryService() {
        return new MfaQueryService();
    }

    @Bean
    public MfaPolicyQueryService mfaPolicyQueryService(MfaPolicyRepository mfaPolicyRepository,
                                                      AppUserRepository appUserRepository,
                                                      @Value("${app.mfa.max-age-days:7}") int defaultMaxAgeDays,
                                                      @Value("${app.mfa.reset-on-startup:false}") boolean defaultResetOnStartup) {
        return new MfaPolicyQueryService(mfaPolicyRepository, appUserRepository,
                defaultMaxAgeDays, defaultResetOnStartup);
    }

    @Bean
    public MfaPolicyCommandHandler mfaPolicyCommandHandler(MfaPolicyRepository mfaPolicyRepository,
                                                            MfaPolicyQueryService mfaPolicyQueryService) {
        return new MfaPolicyCommandHandler(mfaPolicyRepository, mfaPolicyQueryService);
    }

    @Bean
    public BackupConfigCommandHandler backupConfigCommandHandler(BackupConfigRepository configRepo,
                                                                  BackupHistoryRepository historyRepo) {
        return new BackupConfigCommandHandler(configRepo, historyRepo);
    }

    @Bean
    public BackupConfigQueryService backupConfigQueryService(BackupConfigRepository configRepo,
                                                            BackupHistoryRepository historyRepo) {
        return new BackupConfigQueryService(configRepo, historyRepo);
    }

    @Bean
    public MfaRecoveryCommandHandler mfaRecoveryCommandHandler(MfaRecoveryCodeRepository repository,
                                                              MailService mailService,
                                                              @Value("${app.mfa.recovery.expiry-minutes:10}") int expiryMinutes,
                                                              @Value("${app.mfa.recovery.resend-cooldown-seconds:60}") int resendCooldownSeconds,
                                                              @Value("${app.mfa.recovery.expose-code:false}") boolean exposeCode) {
        return new MfaRecoveryCommandHandler(repository, mailService, expiryMinutes, resendCooldownSeconds, exposeCode);
    }

    @Bean
    public MfaRecoveryQueryService mfaRecoveryQueryService(MailService mailService) {
        return new MfaRecoveryQueryService(mailService);
    }

    @Bean
    public PasswordResetCommandHandler passwordResetCommandHandler(PasswordResetTokenRepository repository) {
        return new PasswordResetCommandHandler(repository);
    }

    @Bean
    public PasswordResetQueryService passwordResetQueryService(PasswordResetTokenRepository repository) {
        return new PasswordResetQueryService(repository);
    }

    @Bean
    public LoginCommandHandler loginCommandHandler(AppUserRepository appUserRepository,
                                                  JwtUtil jwtUtil,
                                                  PasswordEncoder passwordEncoder,
                                                  AuditService auditService,
                                                  ActiveSessionCommandHandler sessionCommandHandler,
                                                  SiteRepository siteRepository,
                                                  MfaCommandHandler mfaCommandHandler,
                                                  MfaQueryService mfaQueryService,
                                                  MfaPolicyQueryService mfaPolicyQueryService,
                                                  AuthSessionCommandHandler authSessionCommandHandler,
                                                  UserStateRedisService statePublisher,
                                                  @Value("${app.mfa.mandatory:true}") boolean mfaMandatory) {
        return new LoginCommandHandler(appUserRepository, jwtUtil, passwordEncoder, auditService,
                sessionCommandHandler, siteRepository, mfaCommandHandler, mfaQueryService, mfaPolicyQueryService, authSessionCommandHandler,
                statePublisher, mfaMandatory);
    }

    @Bean
    public SetPasswordCommandHandler setPasswordCommandHandler(AppUserRepository appUserRepository,
                                                              PasswordEncoder passwordEncoder,
                                                              AuditService auditService,
                                                              JwtUtil jwtUtil,
                                                              MfaPolicyQueryService mfaPolicyQueryService,
                                                              @Value("${app.mfa.mandatory:true}") boolean mfaMandatory) {
        return new SetPasswordCommandHandler(appUserRepository, passwordEncoder, auditService, jwtUtil,
                mfaPolicyQueryService, mfaMandatory);
    }

    @Bean
    public ChangePasswordCommandHandler changePasswordCommandHandler(AppUserRepository appUserRepository,
                                                                    PasswordEncoder passwordEncoder,
                                                                    AuditService auditService,
                                                                    MfaQueryService mfaQueryService,
                                                                    JwtUtil jwtUtil) {
        return new ChangePasswordCommandHandler(appUserRepository, passwordEncoder, auditService,
                mfaQueryService, jwtUtil);
    }
}
