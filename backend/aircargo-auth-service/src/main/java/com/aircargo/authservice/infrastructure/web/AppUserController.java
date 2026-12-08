package com.aircargo.authservice.infrastructure.web;

import com.aircargo.common.auth.UserPrincipal;
import com.aircargo.authservice.application.dto.AppUserDTO;
import com.aircargo.authservice.application.dto.ConnectedUserDTO;
import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import com.aircargo.authservice.application.query.ActiveSessionQueryService;
import com.aircargo.authservice.application.query.UserQueryService;
import com.aircargo.authservice.application.command.AppUserCommandHandler;
import com.aircargo.authservice.application.service.AuditService;
import com.aircargo.authservice.application.command.MfaCommandHandler;
import com.aircargo.authservice.application.query.MfaQueryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class AppUserController {

    private final AppUserCommandHandler appUserCommand;
    private final UserQueryService userQuery;
    private final AuditService auditService;
    private final ActiveSessionQueryService sessionQueryService;
    private final MfaCommandHandler mfaCommandHandler;
    private final MfaQueryService mfaQueryService;
    private final AppUserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final com.aircargo.authservice.application.command.PasswordResetCommandHandler passwordResetService;
    private final com.aircargo.authservice.application.service.TokenRevocationService tokenRevocationService;

    @org.springframework.beans.factory.annotation.Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public AppUserController(AppUserCommandHandler appUserCommand, UserQueryService userQuery,
                             AuditService auditService,
                                                           ActiveSessionQueryService sessionQueryService, MfaCommandHandler mfaCommandHandler,
                             MfaQueryService mfaQueryService,
                             AppUserRepository userRepository,
                             com.aircargo.authservice.application.command.PasswordResetCommandHandler passwordResetService,
                             com.aircargo.authservice.application.service.TokenRevocationService tokenRevocationService) {
        this.appUserCommand = appUserCommand;
        this.userQuery = userQuery;
        this.auditService = auditService;
        this.sessionQueryService = sessionQueryService;
        this.mfaCommandHandler = mfaCommandHandler;
        this.mfaQueryService = mfaQueryService;
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.passwordResetService = passwordResetService;
        this.tokenRevocationService = tokenRevocationService;
    }

    @GetMapping
    public List<AppUserDTO> getAll(@RequestParam(required = false) UUID airlineId) {
        return userQuery.getAll(airlineId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppUserDTO> getById(@PathVariable UUID id) {
        return userQuery.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<AppUserDTO> create(@Valid @RequestBody AppUserDTO dto,
                                              @AuthenticationPrincipal UserPrincipal principal,
                                              HttpServletRequest request) {
        if (dto.getSiteIds() == null || dto.getSiteIds().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        if (principal == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        AppUserDTO created = appUserCommand.create(dto);
        auditService.logUserCreate(
                principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                created.getId(),
                AuditService.snapshot(userRepository.findById(created.getId()).orElse(null)),
                request.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AppUserDTO> update(@PathVariable UUID id, @Valid @RequestBody AppUserDTO dto,
                                              @AuthenticationPrincipal UserPrincipal principal,
                                              HttpServletRequest request) {
        if (principal == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        AppUser beforeEntity = userRepository.findById(id).orElse(null);
        return appUserCommand.update(id, dto)
                .map(updated -> {
                    auditService.logUserUpdate(
                            principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                            id,
                            AuditService.snapshot(beforeEntity),
                            AuditService.snapshot(userRepository.findById(id).orElse(null)),
                            "{\"role\":\"" + dto.getRole() + "\",\"isActive\":" + dto.getIsActive() + "}",
                            request.getRemoteAddr());
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest request) {
        if (principal == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        AppUserDTO existing = userQuery.getById(id).orElse(null);
        if (existing == null) return ResponseEntity.notFound().build();
        if (existing.getId().equals(principal.getUserIdAsUuid())) {
            return ResponseEntity.badRequest().build();
        }
        AppUser beforeEntity = userRepository.findById(id).orElse(null);
        boolean removed = appUserCommand.delete(id);
        if (!removed) return ResponseEntity.notFound().build();
        auditService.logUserDelete(
                principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                id, AuditService.snapshot(beforeEntity), request.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<?> resetPassword(@PathVariable UUID id,
                                            @AuthenticationPrincipal UserPrincipal principal,
                                            HttpServletRequest request) {
        AppUserDTO user = userQuery.getById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        appUserCommand.resetPassword(id);
        tokenRevocationService.bump(id);  // la contraseña fue borrada → matar sesiones

        // Enlace de un solo uso (15 min) para que el admin se lo entregue al usuario.
        // El usuario abre el enlace y define su contraseña sin necesidad de conocer la previa.
        String token = passwordResetService.create(user.getId());
        String link = frontendUrl + "/set-password?token=" + token;

        auditService.logPasswordReset(
                principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                id, user.getEmail(), request.getRemoteAddr());
        return ResponseEntity.ok(Map.of(
                "message", "Contraseña restablecida",
                "resetLink", link,
                "expiresMinutes", 15,
                "email", user.getEmail()));
    }

    @GetMapping("/connected")
    public List<ConnectedUserDTO> getConnected() {
        return sessionQueryService.getConnectedUsers();
    }

    @PostMapping("/{id}/mfa/setup")
    public ResponseEntity<?> setupMfa(@PathVariable UUID id) {
        AppUserDTO user = userQuery.getById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        if (Boolean.TRUE.equals(user.getMfaEnabled())) {
            return ResponseEntity.badRequest().body(Map.of("error", "MFA ya está habilitado para este usuario"));
        }
        String secret = mfaQueryService.generateSecret();
        String otpAuthUrl = mfaQueryService.getOtpAuthUrl(user.getEmail(), secret);
        return ResponseEntity.ok(Map.of(
                "secret", secret,
                "otpAuthUrl", otpAuthUrl
        ));
    }

    @PostMapping("/{id}/mfa/enable")
    public ResponseEntity<?> enableMfa(@PathVariable UUID id,
                                        @RequestBody Map<String, String> body,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest request) {
        AppUserDTO user = userQuery.getById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        String secret = body.get("secret");
        String totpCode = body.get("totpCode");
        if (secret == null || totpCode == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "secret y totpCode son requeridos"));
        }
        if (!mfaQueryService.verifyCode(secret, totpCode)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Código TOTP inválido"));
        }
        mfaCommandHandler.enableMfa(id, secret);
        tokenRevocationService.bump(id);
        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                "MFA_ENABLED", "USER", id.toString(), null, request.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "MFA habilitado correctamente"));
    }

    @PostMapping("/{id}/mfa/disable")
    public ResponseEntity<?> disableMfa(@PathVariable UUID id,
                                         @AuthenticationPrincipal UserPrincipal principal,
                                         HttpServletRequest request) {
        AppUserDTO user = userQuery.getById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        mfaCommandHandler.disableMfa(id);
        tokenRevocationService.bump(id);
        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                "MFA_DISABLED", "USER", id.toString(), null, request.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "MFA deshabilitado"));
    }

    @PostMapping("/{id}/mfa/lock")
    public ResponseEntity<?> lockMfa(@PathVariable UUID id,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      HttpServletRequest request) {
        AppUserDTO user = userQuery.getById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        mfaCommandHandler.lockMfa(id);
        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                "MFA_LOCKED", "USER", id.toString(), null, request.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Cuenta bloqueada"));
    }

    @PostMapping("/{id}/mfa/unlock")
    public ResponseEntity<?> unlockMfa(@PathVariable UUID id,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest request) {
        AppUserDTO user = userQuery.getById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        mfaCommandHandler.unlockMfa(id);
        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                "MFA_UNLOCKED", "USER", id.toString(), null, request.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Cuenta desbloqueada"));
    }

    /**
     * Admin: reinicia el MFA de un usuario (deshabilita + limpia secreto + revoca tokens).
     * Fuerza re-enrolamiento en el próximo login (428 MFA_ENROLLMENT_REQUIRED).
     */
    @PostMapping("/{id}/mfa/reset")
    public ResponseEntity<?> resetMfa(@PathVariable UUID id,
                                       @AuthenticationPrincipal UserPrincipal principal,
                                       HttpServletRequest request) {
        AppUserDTO user = userQuery.getById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();
        String beforeSnapshot = com.aircargo.authservice.application.service.AuditService.snapshot(userRepository.findById(id).orElse(null));
        mfaCommandHandler.resetUserMfa(id); // deshabilita MFA + revoca sesiones (bump)
        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                "MFA_RESET_ADMIN", "USER", id.toString(),
                "Admin reinició MFA de " + user.getEmail(),
                beforeSnapshot, com.aircargo.authservice.application.service.AuditService.snapshot(userRepository.findById(id).orElse(null)),
                request.getRemoteAddr());
        return ResponseEntity.ok(Map.of(
                "message", "MFA de " + user.getEmail() + " reiniciado. Deberá configurarlo en su próximo login.",
                "email", user.getEmail()
        ));
    }

    @PostMapping("/{id}/generate-reset-link")
    public ResponseEntity<?> generateResetLink(@PathVariable UUID id,
                                               @AuthenticationPrincipal UserPrincipal principal,
                                               HttpServletRequest request) {
        AppUser user = userRepository.findById(id).orElse(null);
        if (user == null) return ResponseEntity.notFound().build();

        String token = passwordResetService.create(user.getId());
        String link = frontendUrl + "/set-password?token=" + token;

        auditService.log(principal.getUserIdAsUuid(), principal.email(), principal.fullName(),
                com.aircargo.authservice.domain.model.AuditEventType.PASSWORD_RESET, "USER", id.toString(),
                "{\"email\":\"" + user.getEmail() + "\"}", request.getRemoteAddr());

        // El enlace se muestra UNA vez: da acceso a definir contraseña por 15 min y muere al usarse.
        // Nadie conoce la contraseña excepto el usuario que la escribe.
        return ResponseEntity.ok(java.util.Map.of(
                "resetLink", link,
                "expiresMinutes", 15,
                "message", "Enlace de un solo uso válido por 15 minutos. Envíeselo al usuario; expira o muere al usarse."
        ));
    }

}
