package com.aircargo.warehouseservice.application.command;

import com.aircargo.warehouseservice.application.dto.ReceiptPieceDTO;
import com.aircargo.warehouseservice.application.dto.WarehouseReceiptDTO;
import com.aircargo.warehouseservice.application.port.MawbNumberPort;
import com.aircargo.warehouseservice.application.port.ReceiptDocumentPort;
import com.aircargo.warehouseservice.application.port.ReceiptEventPublisher;
import com.aircargo.warehouseservice.application.service.CalcParamsResolver;
import com.aircargo.warehouseservice.domain.calc.CalcParams;
import com.aircargo.warehouseservice.domain.calc.ChargeableCalculator;
import com.aircargo.warehouseservice.domain.model.ReceiptPiece;
import com.aircargo.warehouseservice.domain.model.WarehouseReceipt;
import com.aircargo.warehouseservice.domain.repository.ReceiptPieceRepository;
import com.aircargo.warehouseservice.domain.repository.WarehouseReceiptRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class WarehouseReceiptCommandHandler {

    private static final Logger log = LoggerFactory.getLogger(WarehouseReceiptCommandHandler.class);

    private final WarehouseReceiptRepository receiptRepository;
    private final ReceiptPieceRepository pieceRepository;
    private final MawbNumberPort mawbNumberPort;
    private final ReceiptEventPublisher eventPublisher;
    private final ReceiptDocumentPort documentPort;
    private final CalcParamsResolver calcParamsResolver;

    public WarehouseReceiptCommandHandler(WarehouseReceiptRepository receiptRepository,
                                         ReceiptPieceRepository pieceRepository,
                                         MawbNumberPort mawbNumberPort,
                                         ReceiptEventPublisher eventPublisher,
                                         ReceiptDocumentPort documentPort,
                                         CalcParamsResolver calcParamsResolver) {
        this.receiptRepository = receiptRepository;
        this.pieceRepository = pieceRepository;
        this.mawbNumberPort = mawbNumberPort;
        this.eventPublisher = eventPublisher;
        this.documentPort = documentPort;
        this.calcParamsResolver = calcParamsResolver;
    }

    @Transactional
    @CacheEvict(value = {"warehouse-receipts", "receipt-pieces"}, allEntries = true)
    public WarehouseReceiptDTO emitReceipt(WarehouseReceiptDTO dto, UUID actorId, String actorName) {
        dto.setCreatedByUserId(actorId);
        dto.setCreatedByName(actorName != null ? actorName : "system");
        dto.setCreatedAt(OffsetDateTime.now());
        dto.setReceiptDate(OffsetDateTime.now());
        dto.setSuperseded(false);
        dto.setStatus("EMITTED");

        dto.setMawbNumber(mawbNumberPort.resolve(dto.getMawbId(), dto.getMawbNumber()));

        deleteDraftsForMawb(dto.getMawbId());

        CalcParams params = calcParamsResolver.resolveFor(dto, null);
        applyParamsToDto(dto, params);

        List<ReceiptPieceDTO> pieces = processPieces(dto.getPieces(), params);
        dto.setPieces(pieces);
        calculateTotals(dto, params);

        WarehouseReceipt saved = receiptRepository.save(WarehouseReceiptDTO.toDomain(dto));

        if (saved.getMawbId() != null) {
            receiptRepository.supersedeAllByMawbId(saved.getMawbId(), saved.getId());
        }

        savePieces(pieces, saved.getId());

        documentPort.generateAsync(saved.getId());

        publishReceiptCreatedEvent(saved);

        return WarehouseReceiptDTO.fromDomain(saved);
    }

    @Transactional
    @CacheEvict(value = {"warehouse-receipts", "receipt-pieces"}, allEntries = true)
    public WarehouseReceiptDTO saveDraft(WarehouseReceiptDTO dto, UUID actorId, String actorName) {
        dto.setCreatedByUserId(actorId);
        dto.setCreatedByName(actorName != null ? actorName : "system");
        dto.setCreatedAt(OffsetDateTime.now());
        dto.setReceiptDate(OffsetDateTime.now());
        dto.setSuperseded(false);
        dto.setStatus("DRAFT");

        dto.setMawbNumber(mawbNumberPort.resolve(dto.getMawbId(), dto.getMawbNumber()));

        deleteDraftsForMawb(dto.getMawbId());

        CalcParams params = calcParamsResolver.resolveFor(dto, null);
        applyParamsToDto(dto, params);

        List<ReceiptPieceDTO> pieces = processPieces(dto.getPieces(), params);
        dto.setPieces(pieces);
        calculateTotals(dto, params);

        WarehouseReceipt saved = receiptRepository.save(WarehouseReceiptDTO.toDomain(dto));
        savePieces(pieces, saved.getId());

        return WarehouseReceiptDTO.fromDomain(saved);
    }

    @Transactional
    @CacheEvict(value = {"warehouse-receipts", "receipt-pieces"}, allEntries = true)
    public Optional<WarehouseReceiptDTO> updateReceipt(UUID receiptId, WarehouseReceiptDTO dto) {
        return receiptRepository.findById(receiptId).map(existing -> {
            existing.setShipperName(dto.getShipperName());
            existing.setConsigneeName(dto.getConsigneeName());
            existing.setOrigin(dto.getOrigin());
            existing.setDestination(dto.getDestination());
            existing.setMawbNumber(mawbNumberPort.resolve(existing.getMawbId(), existing.getMawbNumber()));
            existing.setAwbReportedPieces(dto.getAwbReportedPieces());
            existing.setMawbWeightGreatest(dto.getMawbWeightGreatest());
            existing.setShipperReportedWeight(dto.getShipperReportedWeight());
            existing.setCashOnly(dto.getCashOnly());
            existing.setBookedInAcoms(dto.getBookedInAcoms());
            existing.setDocsProvided(dto.getDocsProvided());
            existing.setCustomsCompleted(dto.getCustomsCompleted());
            existing.setPreBuilt(dto.getPreBuilt());
            existing.setLooseTender(dto.getLooseTender());
            existing.setShipperComment(dto.getShipperComment());
            existing.setObservations(dto.getObservations());
            existing.setRemarks(dto.getRemarks());
            existing.setCreatedByName(dto.getCreatedByName());
            existing.setDeliveredByName(dto.getDeliveredByName());
            existing.setDeliveredByIdNum(dto.getDeliveredByIdNum());
            existing.setDeliveredByIdDocUrl(dto.getDeliveredByIdDocUrl());
            existing.setDeliveredBySigUrl(dto.getDeliveredBySigUrl());
            existing.setReceivedByName(dto.getReceivedByName());
            existing.setReceivedByIdNum(dto.getReceivedByIdNum());
            existing.setReceivedByIdDocUrl(dto.getReceivedByIdDocUrl());
            existing.setReceivedBySigUrl(dto.getReceivedBySigUrl());
            existing.setBrokerName(dto.getBrokerName());
            existing.setBrokerIdNum(dto.getBrokerIdNum());
            existing.setBrokerIdDocUrl(dto.getBrokerIdDocUrl());
            existing.setBrokerSigUrl(dto.getBrokerSigUrl());
            existing.setReceiptDocUrl(dto.getReceiptDocUrl());
            existing.setDockSignature(dto.getDockSignature());
            existing.setSupportingDocs(dto.getSupportingDocs());
            existing.setPrintName(dto.getPrintName());
            existing.setCorrectionReason(dto.getCorrectionReason());
            existing.setCorrectedByName(dto.getCorrectedByName());
            existing.setDriverSignatures(dto.getDriverSignatures());
            existing.setOperationalChecks(dto.getOperationalChecks());
            existing.setColdChain(dto.getColdChain());
            existing.setDuaNumber(dto.getDuaNumber());
            existing.setReceivedTempC(dto.getReceivedTempC());
            existing.setColdChainOk(dto.getColdChainOk());
            existing.setSealNumber(dto.getSealNumber());
            existing.setDockBay(dto.getDockBay());

            CalcParams params = calcParamsResolver.resolveFor(dto, existing);
            applyParamsToEntity(existing, params);
            applyParamsToDto(dto, params);

            pieceRepository.deleteByReceiptId(existing.getId());
            List<ReceiptPieceDTO> pieces = processPieces(dto.getPieces(), params);
            dto.setPieces(pieces);
            calculateTotals(dto, params);

            savePieces(pieces, existing.getId());

            existing.setPieceCount(dto.getPieceCount());
            existing.setActualWeightLbs(dto.getActualWeightLbs());
            existing.setActualWeightKg(dto.getActualWeightKg());
            existing.setChargeableWeightLbs(dto.getChargeableWeightLbs());
            existing.setChargeableWeightKg(dto.getChargeableWeightKg());

            existing.setPdfData(null);
            existing.setExcelData(null);

            WarehouseReceipt saved = receiptRepository.save(existing);

            documentPort.generateAsync(saved.getId());

            publishReceiptCreatedEvent(saved);

            return WarehouseReceiptDTO.fromDomain(saved);
        });
    }

    public WarehouseReceiptDTO validateReceipt(WarehouseReceiptDTO dto) {
        CalcParams params = calcParamsResolver.resolveFor(dto, null);
        applyParamsToDto(dto, params);
        List<ReceiptPieceDTO> pieces = processPieces(dto.getPieces(), params);
        dto.setPieces(pieces);
        calculateTotals(dto, params);
        return dto;
    }

    private void savePieces(List<ReceiptPieceDTO> pieces, UUID receiptId) {
        List<ReceiptPiece> entities = pieces.stream()
                .map(ReceiptPieceDTO::toDomain)
                .peek(e -> e.setReceiptId(receiptId))
                .toList();
        pieceRepository.saveAll(entities);
    }

    private List<ReceiptPieceDTO> processPieces(List<ReceiptPieceDTO> pieces, CalcParams params) {
        if (pieces == null || pieces.isEmpty()) return List.of();
        return pieces.stream()
                .peek(p -> ChargeableCalculator.apply(p, params))
                .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
    }

    private void applyParamsToDto(WarehouseReceiptDTO dto, CalcParams params) {
        if (dto == null) return;
        dto.setDimFactorDom(params.dimFactorDom());
        dto.setDimFactorIntl(params.dimFactorIntl());
        dto.setChargeableMethod(params.method().name());
        dto.setRoundUpKg(params.roundUpKg());
        dto.setRoundUpLbs(params.roundUpLbs());
        dto.setMinChargeableKg(params.minChargeableKg());
        dto.setMinChargeableLbs(params.minChargeableLbs());
    }

    private void applyParamsToEntity(WarehouseReceipt entity, CalcParams params) {
        if (entity == null) return;
        entity.setDimFactorDom(params.dimFactorDom());
        entity.setDimFactorIntl(params.dimFactorIntl());
        entity.setChargeableMethod(params.method().name());
        entity.setRoundUpKg(params.roundUpKg());
        entity.setRoundUpLbs(params.roundUpLbs());
        entity.setMinChargeableKg(params.minChargeableKg());
        entity.setMinChargeableLbs(params.minChargeableLbs());
    }

    private void calculateTotals(WarehouseReceiptDTO dto, CalcParams params) {
        if (dto.getPieces() == null || dto.getPieces().isEmpty()) {
            dto.setActualWeightLbs(BigDecimal.ZERO);
            dto.setActualWeightKg(BigDecimal.ZERO);
            dto.setChargeableWeightLbs(BigDecimal.ZERO);
            dto.setChargeableWeightKg(BigDecimal.ZERO);
            dto.setPieceCount(0);
            return;
        }

        ChargeableCalculator.CalcTotals totals = ChargeableCalculator.totals(dto.getPieces(), params);
        dto.setPieceCount(totals.pieceCount());
        dto.setActualWeightLbs(totals.actualWeightLbs());
        dto.setActualWeightKg(totals.actualWeightKg());
        dto.setChargeableWeightLbs(totals.chargeableWeightLbs());
        dto.setChargeableWeightKg(totals.chargeableWeightKg());
    }

    private void deleteDraftsForMawb(UUID mawbId) {
        if (mawbId == null) return;
        List<WarehouseReceipt> drafts = receiptRepository.findByMawbIdAndStatusAndSupersededFalse(mawbId, "DRAFT");
        for (WarehouseReceipt draft : drafts) {
            pieceRepository.deleteByReceiptId(draft.getId());
            receiptRepository.delete(draft);
        }
    }

    private void publishReceiptCreatedEvent(WarehouseReceipt receipt) {
        try {
            eventPublisher.receiptCreated(receipt.getId(), receipt.getMawbId(),
                    receipt.getMawbNumber(), isReceiptComplete(receipt));
        } catch (Exception e) {
            log.warn("Failed to publish receipt.created for receipt {}: {}", receipt.getId(), e.getMessage());
        }
    }

    private boolean isReceiptComplete(WarehouseReceipt receipt) {
        if (receipt.getShipperName() == null || receipt.getShipperName().isBlank()) return false;
        if (receipt.getConsigneeName() == null || receipt.getConsigneeName().isBlank()) return false;
        if (receipt.getOrigin() == null || receipt.getOrigin().isBlank()) return false;
        if (receipt.getDestination() == null || receipt.getDestination().isBlank()) return false;

        if (receipt.getPieceCount() == null || receipt.getPieceCount() <= 0) return false;
        if (receipt.getActualWeightLbs() == null || receipt.getActualWeightLbs().signum() <= 0) return false;

        return !((receipt.getPrintName() == null || receipt.getPrintName().isBlank())
                && (receipt.getDockSignature() == null || receipt.getDockSignature().isBlank()));
    }
}