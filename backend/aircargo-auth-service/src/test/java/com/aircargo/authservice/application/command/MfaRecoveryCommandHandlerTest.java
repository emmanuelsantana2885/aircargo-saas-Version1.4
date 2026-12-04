package com.aircargo.authservice.application.command;

import com.aircargo.authservice.application.command.MfaRecoveryCommandHandler;
import com.aircargo.authservice.infrastructure.integration.MailService;

import com.aircargo.authservice.domain.model.MfaRecoveryCode;
import com.aircargo.authservice.domain.repository.MfaRecoveryCodeRepository;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * La recuperación de MFA no debe permitir bombear correo ni reiniciar el
 * presupuesto de 5 intentos pidiendo un código nuevo.
 */
class MfaRecoveryCommandHandlerTest {

    private static final UUID USER_ID = UUID.randomUUID();

    private final MfaRecoveryCodeRepository repository = mock(MfaRecoveryCodeRepository.class);
    private final MailService mailService = mock(MailService.class);
    private final MfaRecoveryCommandHandler service =
            new MfaRecoveryCommandHandler(repository, mailService, 10, 60, true);

    private MfaRecoveryCode pendingCode(int attempts, OffsetDateTime expiresAt) {
        MfaRecoveryCode code = new MfaRecoveryCode();
        code.setUserId(USER_ID);
        code.setCodeHash("hash-previo");
        code.setAttempts(attempts);
        code.setExpiresAt(expiresAt);
        return code;
    }

    @Test
    void firstRequestSendsCodeAndStartsAtZeroAttempts() {
        when(repository.findByUserId(USER_ID)).thenReturn(List.of());

        Optional<String> code = service.createCode(USER_ID, "user@aircargo.com");

        assertTrue(code.isPresent());
        assertEquals(6, code.get().length());
        verify(repository).save(any(MfaRecoveryCode.class));
        verify(mailService).sendMfaRecoveryCode(eq("user@aircargo.com"), anyString(), anyInt());
    }

    @Test
    void resendWithinCooldownSendsNothingAndKeepsAttempts() {
        MfaRecoveryCode active = pendingCode(3, OffsetDateTime.now().plusMinutes(10));
        when(repository.findByUserId(USER_ID)).thenReturn(List.of(active));

        Optional<String> code = service.createCode(USER_ID, "user@aircargo.com");

        assertTrue(code.isEmpty(), "no debe emitir ni enviar un código nuevo antes del cooldown");
        verify(mailService, never()).sendMfaRecoveryCode(anyString(), anyString(), anyInt());
        assertEquals(3, active.getAttempts(), "el presupuesto de intentos no se reinicia");
        assertEquals("hash-previo", active.getCodeHash());
    }

    @Test
    void resendAfterCooldownRotatesCodeButPreservesAttempts() {
        // expiresAt = now + 9min ⇒ el último envío fue hace 1 min (cooldown de 60 s cumplido).
        MfaRecoveryCode active = pendingCode(4, OffsetDateTime.now().plusMinutes(9));
        when(repository.findByUserId(USER_ID)).thenReturn(List.of(active));

        Optional<String> code = service.createCode(USER_ID, "user@aircargo.com");

        assertTrue(code.isPresent());
        assertNotEquals("hash-previo", active.getCodeHash());
        assertEquals(4, active.getAttempts(), "reenviar NO devuelve intentos gratis");
        verify(mailService).sendMfaRecoveryCode(eq("user@aircargo.com"), anyString(), anyInt());
    }

    @Test
    void expiredCodeIsReplacedAndAttemptsResetForTheNewWindow() {
        MfaRecoveryCode expired = pendingCode(5, OffsetDateTime.now().minusMinutes(1));
        when(repository.findByUserId(USER_ID)).thenReturn(List.of(expired));

        Optional<String> code = service.createCode(USER_ID, "user@aircargo.com");

        assertTrue(code.isPresent());
        verify(repository).save(any(MfaRecoveryCode.class));
        assertNotNull(expired.getUsedAt(), "el código viejo debe quedar invalidado");
    }
}
