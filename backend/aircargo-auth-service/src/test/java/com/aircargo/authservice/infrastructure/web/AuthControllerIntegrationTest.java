package com.aircargo.authservice.infrastructure.web;

import com.aircargo.authservice.domain.model.AppUser;
import com.aircargo.authservice.domain.model.PasswordResetToken;
import com.aircargo.authservice.application.command.PasswordResetCommandHandler;
import com.aircargo.authservice.domain.model.UserRole;
import com.aircargo.authservice.domain.repository.AppUserRepository;
import com.aircargo.common.entity.Airline;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private Airline airline;

    @BeforeEach
    void setUp() {
        this.airline = new Airline();
        Airline airline = this.airline;
        airline.setCode("TST");
        airline.setName("Test Airline");
        airline.setIataCode("TT");
        airline.setCountry("DO");
        airline.setIsActive(true);
        persistEntity(airline);
        entityManager.flush();
    }

    private void persistEntity(Object entity) {
        entityManager.persist(entity);
        entityManager.flush();
    }

    private AppUser user(String email, UserRole role) {
        AppUser appUser = new AppUser();
        appUser.setEmail(email);
        appUser.setFullName("Test User");
        appUser.setRole(role);
        appUser.setAirlineId(airline.getId());
        return appUser;
    }

    @Test
    void login_validUser_returnsToken() throws Exception {
        userRepository.save(user("test@aircargo.com", UserRole.OPERATIONS));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@aircargo.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value("test@aircargo.com"))
                .andExpect(jsonPath("$.role").value("OPERATIONS"));
    }

    @Test
    void login_unknownUser_returns401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@aircargo.com\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_inactiveUser_returns403() throws Exception {
        userRepository.save(user("inactive@aircargo.com", UserRole.OPERATIONS));
        AppUser inactive = userRepository.findByEmail("inactive@aircargo.com").orElseThrow();
        inactive.setIsActive(false);
        userRepository.save(inactive);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"inactive@aircargo.com\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_missingPasswordWhenHashSet_returns428() throws Exception {
        userRepository.save(user("pw@aircargo.com", UserRole.ADMIN));
        AppUser pwUser = userRepository.findByEmail("pw@aircargo.com").orElseThrow();
        pwUser.setPasswordHash(passwordEncoder.encode("CorrectHorse1!"));
        userRepository.save(pwUser);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"pw@aircargo.com\"}"))
                .andExpect(status().isPreconditionRequired());
    }

    @Test
    void login_wrongPassword_returnsGeneric401_sameAsUnknownUser() throws Exception {
        userRepository.save(user("wrongpw@aircargo.com", UserRole.OPERATIONS));
        AppUser u = userRepository.findByEmail("wrongpw@aircargo.com").orElseThrow();
        u.setPasswordHash(passwordEncoder.encode("CorrectHorse1!"));
        userRepository.save(u);

        String wrongPasswordResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"wrongpw@aircargo.com\",\"password\":\"BadPassword9!\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String unknownUserResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@aircargo.com\",\"password\":\"BadPassword9!\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        org.junit.jupiter.api.Assertions.assertEquals(
                objectMapper.readTree(unknownUserResponse).get("error").asText(),
                objectMapper.readTree(wrongPasswordResponse).get("error").asText());
    }

    @Test
    void login_wrongPasswordOnInactiveOrBlockedAccount_returnsGeneric401_notState() throws Exception {
        // Audit 5d: el estado de la cuenta (inactivo/bloqueado) NO se revela a
        // quien no conoce la contraseña — misma respuesta genérica que email inexistente.
        userRepository.save(user("state@aircargo.com", UserRole.OPERATIONS));
        AppUser inactivo = userRepository.findByEmail("state@aircargo.com").orElseThrow();
        inactivo.setPasswordHash(passwordEncoder.encode("CorrectHorse1!"));
        inactivo.setIsActive(false);
        userRepository.save(inactivo);

        userRepository.save(user("stateBlocked@aircargo.com", UserRole.OPERATIONS));
        AppUser bloqueado = userRepository.findByEmail("stateBlocked@aircargo.com").orElseThrow();
        bloqueado.setPasswordHash(passwordEncoder.encode("CorrectHorse1!"));
        bloqueado.setBlocked(true);
        userRepository.save(bloqueado);

        String inactivoResp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"state@aircargo.com\",\"password\":\"BadPassword9!\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String bloqueadoResp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"stateBlocked@aircargo.com\",\"password\":\"BadPassword9!\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String unknownResp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@aircargo.com\",\"password\":\"BadPassword9!\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String generic = objectMapper.readTree(unknownResp).get("error").asText();
        org.junit.jupiter.api.Assertions.assertEquals(generic,
                objectMapper.readTree(inactivoResp).get("error").asText());
        org.junit.jupiter.api.Assertions.assertEquals(generic,
                objectMapper.readTree(bloqueadoResp).get("error").asText());
    }

    @Test
    void login_correctPasswordOnInactiveOrBlockedAccount_stillRevealsState() throws Exception {
        // UX preservada: con la contraseña CORRECTA el estado sí se informa.
        userRepository.save(user("stateok@aircargo.com", UserRole.OPERATIONS));
        AppUser inactivo = userRepository.findByEmail("stateok@aircargo.com").orElseThrow();
        inactivo.setPasswordHash(passwordEncoder.encode("CorrectHorse1!"));
        inactivo.setIsActive(false);
        userRepository.save(inactivo);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"stateok@aircargo.com\",\"password\":\"CorrectHorse1!\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Usuario inactivo"));
    }

    @Test
    void login_locksAccountAfterFiveFailedAttempts() throws Exception {
        userRepository.save(user("lockme@aircargo.com", UserRole.OPERATIONS));
        AppUser u = userRepository.findByEmail("lockme@aircargo.com").orElseThrow();
        u.setPasswordHash(passwordEncoder.encode("CorrectHorse1!"));
        userRepository.save(u);

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"lockme@aircargo.com\",\"password\":\"Nope1234!\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("Email y/o contraseña incorrectos"));
        }

        // 6th attempt: even the correct password is rejected while locked
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"lockme@aircargo.com\",\"password\":\"CorrectHorse1!\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("bloqueada")));

        AppUser locked = userRepository.findByEmail("lockme@aircargo.com").orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(5, locked.getFailedLoginAttempts());
        org.junit.jupiter.api.Assertions.assertNotNull(locked.getLockedUntil());
    }

    @Test
    void login_invalidEmailFormat_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void setPassword_weakPassword_returns400() throws Exception {
        userRepository.save(user("weakpw@aircargo.com", UserRole.OPERATIONS));

        mockMvc.perform(post("/api/auth/set-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"weakpw@aircargo.com\",\"newPassword\":\"weak\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void auditEvents_recordedForLogins_andServedByQuerySide() throws Exception {
        userRepository.save(user("audited@aircargo.com", UserRole.OPERATIONS));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"audited@aircargo.com\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ghost@aircargo.com\",\"password\":\"Whatever1!\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/audit-logs/security"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.action == 'LOGIN_SUCCEEDED')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.action == 'LOGIN_FAILED')]").isNotEmpty());
    }

    @Test
    void createUser_invalidEmail_returns400() throws Exception {
        String body = """
                {"email":"broken-email","fullName":"X","role":"READ_ONLY",
                 "airlineId":"%s","siteIds":["00000000-0000-0000-0000-00000000000a"]}
                """.formatted(airline.getId());

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetToken_invalid_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"no-existe\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetToken_fullFlow_setsPasswordAndSingleUse() throws Exception {
        AppUser u = userRepository.save(user("reset@aircargo.com", UserRole.OPERATIONS));

        String raw = "tok-" + java.util.UUID.randomUUID();
        var prt = new com.aircargo.authservice.infrastructure.persistence.entity.PasswordResetTokenJpaEntity();
        prt.setUserId(u.getId());
        prt.setTokenHash(PasswordResetCommandHandler.sha256Hex(raw));
        prt.setExpiresAt(java.time.OffsetDateTime.now().plusMinutes(15));
        persistEntity(prt);
        entityManager.flush();

        // contraseña débil rechazada
        mockMvc.perform(post("/api/auth/set-password-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("token", raw, "newPassword", "weak"))))
                .andExpect(status().isBadRequest());

        // contraseña fuerte aceptada y devuelve JWT
        mockMvc.perform(post("/api/auth/set-password-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("token", raw, "newPassword", "CorrectHorse1!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());

        // el token ya fue consumido → reuso rechazado
        mockMvc.perform(post("/api/auth/set-password-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("token", raw, "newPassword", "OtherHorse1!"))))
                .andExpect(status().isBadRequest());

        // la nueva contraseña autentica
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "email", "reset@aircargo.com", "password", "CorrectHorse1!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    @Test
    void refresh_rotationChain_graceThenReuse_revokesFamily() throws Exception {
        userRepository.save(user("rot@aircargo.com", UserRole.OPERATIONS));

        // login → la sesión emite el refresh token T1 y quedó latiendo (heartbeat)
        String loginBody = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rot@aircargo.com\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String t1 = objectMapper.readTree(loginBody).get("refreshToken").asText();
        AppUser u = userRepository.findByEmail("rot@aircargo.com").orElseThrow();

        // 1) refresh válido → 200 + sucesor T2 (rotación atómica)
        String rotatedBody = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + t1 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String t2 = objectMapper.readTree(rotatedBody).get("refreshToken").asText();
        org.junit.jupiter.api.Assertions.assertFalse(t2.isBlank());

        // 2) re-presentación del MISMO T1 → 200 en gracia (multi-pestaña tolerada)
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + t1 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // el sucesor legítimo T2 sigue rotando (la familia NO fue revocada)
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + t2 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // 3) reuso repetido del mismo T1 → robo → 401 y TODA la familia revocada
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + t1 + "\"}"))
                .andExpect(status().isUnauthorized());

        // el sucesor legítimo T2 ya NO refresca (revocado por la familia)
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + t2 + "\"}"))
                .andExpect(status().isUnauthorized());

        // auditoría de seguridad registró la gracia y el robo
        mockMvc.perform(get("/api/audit-logs/security"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.action == 'REFRESH_TOKEN_GRACE_ROTATED')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.action == 'REFRESH_TOKEN_REUSE')]").isNotEmpty());

        // TODAS las filas de la familia quedaron revoked=true en auth_session
        entityManager.flush();
        entityManager.clear();
        Number revoked = (Number) entityManager.createNativeQuery(
                "SELECT count(*) FROM auth_session WHERE user_id = :id AND revoked = true")
                .setParameter("id", u.getId()).getSingleResult();
        org.junit.jupiter.api.Assertions.assertTrue(revoked.longValue() >= 3,
                "La familia de sesiones debe quedar revocada");
    }

    @Test
    void auditRetention_purgeEliminaEventosAnterioresAlCorte(@Autowired com.aircargo.authservice.infrastructure.config.AuditRetentionJob job) {
        java.util.UUID userId = java.util.UUID.randomUUID();
        // evento reciente (debe sobrevivir) y evento de hace 25 meses (debe eliminarse)
        entityManager.createNativeQuery(
            "INSERT INTO audit_event (id, event_type, created_at) VALUES (:id, 'TEST', now())")
            .setParameter("id", java.util.UUID.randomUUID()).executeUpdate();
        entityManager.createNativeQuery(
            "INSERT INTO audit_event (id, event_type, created_at) VALUES (:id, 'TEST', DATEADD(MONTH, -25, now()))")
            .setParameter("id", userId).executeUpdate();
        entityManager.flush();
        entityManager.clear();

        job.purgeExpiredAudit();

        Object recent = entityManager.createNativeQuery(
            "SELECT count(*) FROM audit_event WHERE event_type='TEST'")
            .getSingleResult();
        org.junit.jupiter.api.Assertions.assertEquals(1L, ((Number) recent).longValue());
    }
}
