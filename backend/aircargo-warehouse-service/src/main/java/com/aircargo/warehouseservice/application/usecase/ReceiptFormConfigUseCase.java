package com.aircargo.warehouseservice.application.usecase;

import com.aircargo.warehouseservice.application.dto.ReceiptFormConfigDTO;
import com.aircargo.warehouseservice.domain.model.ReceiptFormConfig;
import com.aircargo.warehouseservice.domain.repository.ReceiptFormConfigRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Funciones opcionales (sello y muelle) del formulario de recibo. */
public class ReceiptFormConfigUseCase {

    private final ReceiptFormConfigRepository repository;

    public ReceiptFormConfigUseCase(ReceiptFormConfigRepository repository) {
        this.repository = repository;
    }

    /** Current settings; creates the single row with both fields disabled when missing. */
    @Transactional
    public ReceiptFormConfigDTO get() {
        return ReceiptFormConfigDTO.fromDomain(loadOrCreate());
    }

    @Transactional
    public ReceiptFormConfigDTO save(ReceiptFormConfigDTO dto, UUID updatedBy) {
        ReceiptFormConfig config = loadOrCreate();
        // Partial payloads keep the current value instead of silently disabling a field.
        if (dto.getSealNumberEnabled() != null) config.setSealNumberEnabled(dto.getSealNumberEnabled());
        if (dto.getDockBayEnabled() != null) config.setDockBayEnabled(dto.getDockBayEnabled());
        config.setUpdatedBy(updatedBy);
        return ReceiptFormConfigDTO.fromDomain(repository.save(config));
    }

    private ReceiptFormConfig loadOrCreate() {
        return repository.findFirstByOrderByUpdatedAtAsc().orElseGet(() -> {
            ReceiptFormConfig created = new ReceiptFormConfig();
            created.setId(UUID.randomUUID());
            return repository.save(created);
        });
    }
}
