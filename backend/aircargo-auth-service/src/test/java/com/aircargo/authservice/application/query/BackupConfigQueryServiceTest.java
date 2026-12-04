package com.aircargo.authservice.application.query;

import com.aircargo.authservice.application.command.BackupConfigCommandHandler;
import com.aircargo.authservice.application.query.BackupConfigQueryService;

import com.aircargo.authservice.application.dto.BackupDTOs;
import com.aircargo.authservice.domain.model.BackupConfig;
import com.aircargo.authservice.domain.repository.BackupConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests del servicio de configuración de backups:
 * resolución de carpeta por defecto, validaciones de update y merge null-safe.
 */
@ExtendWith(MockitoExtension.class)
class BackupConfigQueryServiceTest {

    @Mock
    private BackupConfigRepository configRepo;

    private BackupConfigQueryService queryService;
    private BackupConfigCommandHandler commandHandler;

    @BeforeEach
    void setUp() {
        queryService = new BackupConfigQueryService(configRepo, null);
        commandHandler = new BackupConfigCommandHandler(configRepo, null);
    }

    private BackupConfig entity(String dir) {
        BackupConfig backupConfig = new BackupConfig();
        backupConfig.setId(1);
        backupConfig.setBackupDir(dir);
        backupConfig.setKeepDays(30);
        backupConfig.setCompressLevel(6);
        backupConfig.setAutoBackupEnabled(true);
        backupConfig.setAutoBackupSchedule("0 2 * * ?");
        backupConfig.setNotifyOnSuccess(false);
        backupConfig.setNotifyOnFailure(true);
        return backupConfig;
    }

    @Test
    void getConfig_resuelveCadenaVaciaACarpetaDefaultDelSistema() {
        when(configRepo.findById()).thenReturn(Optional.of(entity("")));
        BackupDTOs.BackupConfigDTO dto = queryService.getConfig();
        assertTrue(dto.getBackupDir().endsWith("/aircargo-backups"),
                "'' debe resolverse a $HOME/aircargo-backups, fue: " + dto.getBackupDir());
    }

    @Test
    void getConfig_sinFilaEnBd_devuelveDefaults() {
        when(configRepo.findById()).thenReturn(Optional.empty());
        BackupDTOs.BackupConfigDTO dto = queryService.getConfig();
        assertEquals(30, dto.getKeepDays());
        assertEquals(6, dto.getCompressLevel());
        assertNotNull(dto.getBackupDir());
    }

    @Test
    void updateConfig_rutaRelativa_rechazada() {
        BackupDTOs.BackupConfigDTO dto = BackupDTOs.BackupConfigDTO.builder()
                .backupDir("carpeta-relativa").build();
        assertThrows(IllegalArgumentException.class, () -> commandHandler.updateConfig(dto));
    }

    @Test
    void updateConfig_carpetaVacia_rechazada() {
        BackupDTOs.BackupConfigDTO dto = BackupDTOs.BackupConfigDTO.builder()
                .backupDir("   ").build();
        assertThrows(IllegalArgumentException.class, () -> commandHandler.updateConfig(dto));
    }

    @Test
    void updateConfig_creaLaCarpetaSiNoExiste() {
        java.io.File nueva = new java.io.File("/tmp/aircargo-test-backup-" + System.nanoTime());
        try {
            assertFalse(nueva.exists());
            when(configRepo.findById()).thenReturn(Optional.of(entity("")));
            BackupDTOs.BackupConfigDTO dto = BackupDTOs.BackupConfigDTO.builder()
                    .backupDir(nueva.getAbsolutePath()).build();
            commandHandler.updateConfig(dto);
            assertTrue(nueva.isDirectory(), "La carpeta debe crearse automáticamente");
            ArgumentCaptor<BackupConfig> captor = ArgumentCaptor.forClass(BackupConfig.class);
            verify(configRepo).save(captor.capture());
            assertEquals(nueva.getAbsolutePath(), captor.getValue().getBackupDir());
        } finally {
            nueva.delete();
        }
    }

    @Test
    void updateConfig_mergeNullSafe_noPisaCamposNoEnviados() {
        String tmpDir = "/tmp/aircargo-test-backup-" + System.nanoTime();
        when(configRepo.findById()).thenReturn(Optional.of(entity(tmpDir)));
        when(configRepo.save(any(BackupConfig.class))).thenAnswer(inv -> inv.getArgument(0));
        // Solo envía backupDir — keepDays/compressLevel deben conservarse
        BackupDTOs.BackupConfigDTO dto = BackupDTOs.BackupConfigDTO.builder()
                .backupDir(tmpDir).build();
        BackupDTOs.BackupConfigDTO saved = commandHandler.updateConfig(dto);

        assertEquals(30, saved.getKeepDays());
        assertEquals(6, saved.getCompressLevel());
        verify(configRepo).save(any(BackupConfig.class));
    }

    @Test
    void updateConfig_compresionFueraDeRango_rechazada() {
        String tmpDir = "/tmp/aircargo-test-backup-" + System.nanoTime();
        when(configRepo.findById()).thenReturn(Optional.of(entity(tmpDir)));
        BackupDTOs.BackupConfigDTO dto = BackupDTOs.BackupConfigDTO.builder()
                .backupDir(tmpDir).compressLevel(11).build();
        assertThrows(IllegalArgumentException.class, () -> commandHandler.updateConfig(dto));
    }
}
