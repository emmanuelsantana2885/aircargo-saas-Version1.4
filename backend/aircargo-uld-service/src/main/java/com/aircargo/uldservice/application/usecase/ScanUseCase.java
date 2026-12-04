package com.aircargo.uldservice.application.usecase;

import com.aircargo.uldservice.application.dto.ScanLookupDTO;
import com.aircargo.uldservice.application.dto.ScanPieceRequest;
import com.aircargo.uldservice.application.dto.ScanPieceResult;
import com.aircargo.uldservice.application.port.MawbGateway;
import com.aircargo.uldservice.domain.model.PieceSource;
import com.aircargo.uldservice.domain.model.Uld;
import com.aircargo.uldservice.domain.model.UldAwb;
import com.aircargo.uldservice.domain.model.UldPiece;
import com.aircargo.uldservice.domain.repository.UldAwbRepository;
import com.aircargo.uldservice.domain.repository.UldPieceRepository;
import com.aircargo.uldservice.domain.repository.UldRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Casos de uso del escáner: resolución de códigos y registro de piezas en el ULD. */
public class ScanUseCase {

    private final UldRepository uldRepository;
    private final UldAwbRepository uldAwbRepository;
    private final UldPieceRepository uldPieceRepository;
    private final MawbGateway mawbGateway;

    public ScanUseCase(UldRepository uldRepository,
                       UldAwbRepository uldAwbRepository,
                       UldPieceRepository uldPieceRepository,
                       MawbGateway mawbGateway) {
        this.uldRepository = uldRepository;
        this.uldAwbRepository = uldAwbRepository;
        this.uldPieceRepository = uldPieceRepository;
        this.mawbGateway = mawbGateway;
    }

    @Transactional(readOnly = true)
    public ScanLookupDTO lookup(String code, UUID uldId) {
        String normalized = normalizeCode(code);

        // 1. Try as MAWB (raw code first, then normalized)
        Optional<MawbGateway.MawbRef> mawb = findMawbByCode(normalized);
        if (mawb.isPresent()) {
            return buildMawbLookup(mawb.get(), uldId);
        }

        // 1b. Try as HAWB (resolves to its parent MAWB)
        Optional<MawbGateway.HawbRef> hawb = findHawbByCode(normalized);
        if (hawb.isPresent() && hawb.get().mawbId() != null) {
            Optional<MawbGateway.MawbRef> parent = mawbGateway.findById(hawb.get().mawbId());
            if (parent.isPresent()) {
                return buildMawbLookup(parent.get(), uldId);
            }
        }

        // 2. Try as ULD number
        Optional<Uld> uldOpt = uldRepository.findAll().stream()
                .filter(u -> u.getUldNumber() != null && normalizeCode(u.getUldNumber()).equals(normalized))
                .findFirst();
        return uldOpt.map(this::buildUldLookup).orElse(null);
    }

    @Transactional
    @CacheEvict(value = {"uld-awbs", "ulds"}, allEntries = true)
    public ScanPieceResult registerPiece(ScanPieceRequest request, UUID scannedBy) {
        Uld uld = uldRepository.findById(request.getUldId())
                .orElseThrow(() -> new IllegalArgumentException("ULD no encontrada: " + request.getUldId()));

        String normalized = normalizeCode(request.getAwbNumber());

        // Resolve scanned code: first as MAWB, then as HAWB (resolves to its parent MAWB)
        Optional<MawbGateway.MawbRef> mawb = findMawbByCode(normalized);
        String hawbNumber = request.getHawbNumber();

        if (mawb.isEmpty()) {
            // Scanned code may be a HAWB number: resolve it to its parent MAWB
            Optional<MawbGateway.HawbRef> hawb = findHawbByCode(normalized);
            if (hawb.isPresent() && hawb.get().mawbId() != null) {
                mawb = mawbGateway.findById(hawb.get().mawbId());
                if (mawb.isPresent() && (hawbNumber == null || hawbNumber.isBlank())) {
                    hawbNumber = hawb.get().hawbNumber();
                }
            }
        }

        if (mawb.isEmpty()) {
            return errorResult("Código no reconocido: " + request.getAwbNumber());
        }
        MawbGateway.MawbRef ref = mawb.get();

        // Check piece limit
        long existingCount = uldPieceRepository.countByUldIdAndMawbId(uld.getId(), ref.id());
        int maxAllowed = getMaxPieces(ref);

        if (existingCount >= maxAllowed && maxAllowed > 0) {
            return errorResult("Límite alcanzado: " + existingCount + "/" + maxAllowed +
                    " piezas para " + ref.awbNumber());
        }

        int nextPieceNumber = (int) existingCount + 1;

        UldPiece piece = new UldPiece();
        piece.setUldId(uld.getId());
        piece.setMawbId(ref.id());
        piece.setAwbNumber(ref.awbNumber());
        piece.setHawbNumber(hawbNumber);
        piece.setPieceNumber(nextPieceNumber);
        piece.setSource("BARCODE".equalsIgnoreCase(request.getSource()) ? PieceSource.BARCODE : PieceSource.MANUAL);
        piece.setScannedBy(scannedBy);
        piece.setScannedAt(OffsetDateTime.now());
        uldPieceRepository.save(piece);

        upsertUldAwb(uld.getId(), ref, nextPieceNumber);

        ScanPieceResult result = new ScanPieceResult();
        result.setSuccess(true);
        result.setMessage("Pieza #" + nextPieceNumber + " registrada");
        result.setPieceNumber(nextPieceNumber);
        result.setAwbNumber(ref.awbNumber());
        result.setMawbId(ref.id().toString());
        result.setTotalOnUld((int) existingCount + 1);
        result.setAvailablePieces(Math.max(0, maxAllowed - (int) existingCount - 1));
        return result;
    }

    @Transactional
    @CacheEvict(value = {"uld-awbs", "ulds"}, allEntries = true)
    public boolean undoLastPiece(UUID uldId, UUID mawbId) {
        Optional<UldPiece> lastOpt = uldPieceRepository.findLastByUldIdAndMawbId(uldId, mawbId);
        if (lastOpt.isEmpty()) return false;

        uldPieceRepository.delete(lastOpt.get());

        long remaining = uldPieceRepository.countByUldIdAndMawbId(uldId, mawbId);
        uldAwbRepository.findByUldIdAndMawbId(uldId, mawbId).ifPresent(uldAwb -> {
            uldAwb.setPieces((int) remaining);
            uldAwbRepository.save(uldAwb);
        });

        return true;
    }

    private String normalizeCode(String code) {
        if (code == null) return "";
        return code.replaceAll("[\\s\\-]", "").toUpperCase();
    }

    /**
     * Rebuild the canonical IATA form {@code XXX-XXXXXXXX} from an 11-digit code
     * (e.g. {@code 40605444320} -> {@code 406-05444320}). Returns the input unchanged
     * if it is not an 11-digit number.
     */
    private String toIataForm(String code) {
        if (code != null && code.matches("\\d{11}")) {
            return code.substring(0, 3) + "-" + code.substring(3);
        }
        return code;
    }

    /**
     * Lookup a MAWB by the scanned code. The code may be scanned with or without
     * IATA separators while mawb-service stores the canonical dashed form and matches
     * it exactly: we try the canonical form first, then the raw code.
     */
    private Optional<MawbGateway.MawbRef> findMawbByCode(String code) {
        String dashed = toIataForm(code);
        if (!dashed.equals(code)) {
            Optional<MawbGateway.MawbRef> mawb = mawbGateway.findByAwbNumber(dashed);
            if (mawb.isPresent()) return mawb;
        }
        return mawbGateway.findByAwbNumber(code);
    }

    private Optional<MawbGateway.HawbRef> findHawbByCode(String code) {
        String dashed = toIataForm(code);
        if (!dashed.equals(code)) {
            Optional<MawbGateway.HawbRef> hawb = mawbGateway.findByHawbNumber(dashed);
            if (hawb.isPresent()) return hawb;
        }
        return mawbGateway.findByHawbNumber(code);
    }

    private int getMaxPieces(MawbGateway.MawbRef mawb) {
        return mawb.pieces() != null ? mawb.pieces() : 0;
    }

    private ScanLookupDTO buildMawbLookup(MawbGateway.MawbRef mawb, UUID uldId) {
        ScanLookupDTO dto = new ScanLookupDTO();
        dto.setType("MAWB");
        dto.setAwbNumber(mawb.awbNumber());
        dto.setMawbId(mawb.id().toString());
        dto.setShipperName(mawb.shipperName());
        dto.setConsigneeName(mawb.consigneeName());
        dto.setCommodityType(mawb.commodityType() != null ? mawb.commodityType() : "DRY_CARGO");
        dto.setDestination(mawb.destination());
        dto.setReservedPieces(mawb.pieces() != null ? mawb.pieces() : 0);

        int assigned = uldAwbRepository.findByMawbId(mawb.id()).stream()
                .mapToInt(link -> link.getPieces() != null ? link.getPieces() : 0)
                .sum();
        dto.setAssignedTotal(assigned);

        int maxAllowed = getMaxPieces(mawb);
        dto.setAvailablePieces(Math.max(0, maxAllowed - assigned));

        if (uldId != null) {
            long existingOnUld = uldPieceRepository.countByUldIdAndMawbId(uldId, mawb.id());
            dto.setExistingOnUld((int) existingOnUld);
        }

        return dto;
    }

    private ScanLookupDTO buildUldLookup(Uld uld) {
        ScanLookupDTO dto = new ScanLookupDTO();
        dto.setType("ULD");
        dto.setUldId(uld.getId().toString());
        dto.setUldNumber(uld.getUldNumber());
        dto.setUldType(uld.getUldType() != null ? uld.getUldType() : "UNK");
        dto.setFlightId(uld.getFlightId() != null ? uld.getFlightId().toString() : null);
        dto.setStatus(uld.getStatus() != null ? uld.getStatus().name() : "OPEN");

        int totalPieces = uldPieceRepository.findByUldId(uld.getId()).size();
        dto.setCurrentPieces(totalPieces);
        return dto;
    }

    private void upsertUldAwb(UUID uldId, MawbGateway.MawbRef mawb, int pieceCount) {
        Optional<UldAwb> existing = uldAwbRepository.findByUldIdAndMawbId(uldId, mawb.id());
        if (existing.isPresent()) {
            UldAwb awb = existing.get();
            awb.setPieces(pieceCount);
            uldAwbRepository.save(awb);
        } else {
            UldAwb awb = new UldAwb();
            awb.setUldId(uldId);
            awb.setMawbId(mawb.id());
            awb.setMawbLabel(mawb.awbNumber());
            awb.setDestination(mawb.destination());
            awb.setPieces(pieceCount);
            awb.setPiecesPct(100);
            uldAwbRepository.save(awb);
        }
    }

    private ScanPieceResult errorResult(String message) {
        ScanPieceResult result = new ScanPieceResult();
        result.setSuccess(false);
        result.setError(message);
        return result;
    }
}
