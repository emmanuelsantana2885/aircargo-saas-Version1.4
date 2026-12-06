package com.aircargo.mobile.shared.scanning

import kotlinx.serialization.Serializable

/**
 * Extended scan contracts aligned with the backend wire.
 *
 * This file remodels the existing mobile scan models so they match the real
 * backend shapes:
 * - [ScanLookup](https://github.com/aircargo-saas/aircargo-saas-Version1.4/blob/main/backend/aircargo-uld-service/src/main/java/com/aircargo/uldservice/application/usecase/ScanLookupDTO.java)
 * - [ScanPieceRequest](https://github.com/aircargo-saas/aircargo-saas-Version1.4/blob/main/backend/aircargo-uld-service/src/main/java/com/aircargo/uldservice/application/dto/ScanPieceRequest.java)
 * - [ScanPieceResult](https://github.com/aircargo-saas/aircargo-saas-Version1.4/blob/main/backend/aircargo-uld-service/src/main/java/com/aircargo/uldservice/application/dto/ScanPieceResult.java)
 *
 * Existing local commands ([ScanPieceCommand], [QueuedPieceScan])
 * and warehouse command compat types ([UldCreateCommand], [UldSealUpdateCommand])
 * are preserved because [GatewayScanningService] and [ScanningOutboxSender]
 * encode/decode them.
 * The new [ScanPieceRequest] + [ScanPieceResult] are the mobile-facing API
 * shapes the UI should bind to when reading server responses.
 */

// ------------------------------------------------------------------
// Warehouse command compat types — re-exported from the warehouse package
// so the scanning seam can encode/decode them without a separate import.
// ------------------------------------------------------------------
@Serializable
data class UldCreateCommand(
    val airlineId: String? = null,
    val flightId: String = "",
    val uldNumber: String = "",
    val uldType: String = "PMC",
    val sealNumber: String = "",
    val status: String = "OPEN",
    val skipOperatorValidation: Boolean = true,
)

/** Legacy local seal-update command, kept for compatibility. */
@Serializable
data class UldSealUpdateCommand(
    val uldId: String = "",
    val sealNumber: String = "",
)

@Serializable
data class ScanModelsBar(
    val discarded: Boolean = false,
)

/**
 * Server response for a MAWB/HAWB/ULD lookup.
 *
 * Extends the prior mobile [ScanLookup] with the extra fields the backend
 * returns: shipper/consignee, commodity, reserved/assigned counts, and the
 * current piece count on the ULD being scanned.
 */
@Serializable
data class ScanLookup(
    val type: String = "",
    val awbNumber: String? = null,
    val mawbId: String? = null,
    val shipperName: String? = null,
    val consigneeName: String? = null,
    val commodityType: String? = null,
    val destination: String? = null,
    val reservedPieces: Int = 0,
    val receivedPieces: Int = 0,
    val assignedTotal: Int = 0,
    val availablePieces: Int = 0,
    val existingOnUld: Int = 0,
    val hawbNumber: String? = null,
    val hawbPieces: Int? = null,
    val uldId: String? = null,
    val uldNumber: String? = null,
    val uldType: String? = null,
    val flightId: String? = null,
    val status: String? = null,
    val currentPieces: Int = 0,
) {
    /** Backwards-compatible alias used by the existing scanning workflow. */
    val piecesAvailable: Int get() = availablePieces

    /** Pieces already recorded on this ULD in the current workflow. */
    val piecesOnUld: Int get() = existingOnUld

    /** Whether this lookup represents a MAWB (the server returns type="MAWB"). */
    val isMawb: Boolean get() = type.uppercase() == "MAWB"

    /** Whether this lookup represents a HAWB. */
    val isHawb: Boolean get() = type.uppercase() == "HAWB"

    /** Whether the scanned code is an existing ULD. */
    val isUld: Boolean get() = type.uppercase() == "ULD"

    /** Local summary label for the receipt row / piece badge. */
    val assetLabel: String
        get() = when {
            isUld -> uldNumber ?: awbNumber ?: ""
            isMawb || isHawb -> awbNumber ?: ""
            else -> awbNumber ?: ""
        }
}

/**
 * Request the backend expects for registering a scanned piece.
 *
 * The server requires `uldId` (non-null) and uses `source` defaulting to
 * `BARCODE`. `hawbNumber` is optional.
 */
@Serializable
data class ScanPieceRequest(
    val uldId: String = "",
    val awbNumber: String = "",
    val hawbNumber: String? = null,
    val source: String = "BARCODE",
    val scannedBy: String? = null,
) {
    companion object {
        /** Empty request used as a template before the scan workflow fills it. */
        val EMPTY = ScanPieceRequest()
    }
}

/**
 * Server response after registering a piece.
 *
 * Matches `ScanPieceResult` fields: success, message, pieceNumber, awbNumber,
 * mawbId, totalOnUld, availablePieces, error, warning.
 */
@Serializable
data class ScanPieceResult(
    val success: Boolean = false,
    val message: String? = null,
    val pieceNumber: Int? = null,
    val awbNumber: String? = null,
    val mawbId: String? = null,
    val totalOnUld: Int? = null,
    val availablePieces: Int? = null,
    val error: String? = null,
    val warning: String? = null,
) {
    val isConfirmed: Boolean get() = success && !error.isNullOrBlank()
    val errorText: String? get() = error ?: message
}

// ------------------------------------------------------------------
// Compatibility aliases — do not remove: outbox sender + gateway service
// still encode/decode these shapes today.
// ------------------------------------------------------------------

/**
 * Local command used by the scanning workflow today.
 * Kept for compatibility with [GatewayScanningService] and [ScanningOutboxSender].
 */
@Serializable
data class ScanPieceCommand(
    val uldId: String? = null,
    val awbNumber: String = "",
    val source: String = "BARCODE",
    val hawbNumber: String? = null,
)

/**
 * Queued piece scan stored in the offline outbox.
 */
@Serializable
data class QueuedPieceScan(
    val uldId: String? = null,
    val awbNumber: String = "",
    val source: String = "BARCODE",
    val hawbNumber: String? = null,
)

/**
 * Backwards-compatible lookup used by older parts of the controller.
 * Prefer [ScanLookup] for new UI binding; this type remains so the existing
 * `ScanWorkflowController` pieces do not break while they migrate.
 */
@Serializable
data class ScanLookupMinimal(
    val type: String = "",
    val awbNumber: String? = null,
    val mawbId: String? = null,
    val availablePieces: Int = 0,
    val existingOnUld: Int = 0,
    val uldId: String? = null,
    val uldNumber: String? = null,
    val uldType: String? = null,
    val flightId: String? = null,
    val status: String? = null,
) {
    companion object {
        /** Project a full [ScanLookup] back into the minimal shape when needed. */
        fun from(full: ScanLookup): ScanLookupMinimal = ScanLookupMinimal(
            type = full.type,
            awbNumber = full.awbNumber,
            mawbId = full.mawbId,
            availablePieces = full.availablePieces,
            existingOnUld = full.existingOnUld,
            uldId = full.uldId,
            uldNumber = full.uldNumber,
            uldType = full.uldType,
            flightId = full.flightId,
            status = full.status,
        )
    }
}

// ------------------------------------------------------------------
// Shared parsing helpers (mirrored from the existing ScanModels)
// ------------------------------------------------------------------

enum class ScanCodeType { ULD, SEAL, AIR_WAYBILL, UNKNOWN }

fun classifyScanCode(rawCode: String): ScanCodeType {
    val code = rawCode.trim().uppercase()
    if (code.isEmpty()) return ScanCodeType.UNKNOWN
    val normalized = code.replace("-", "").replace(" ", "")
    if (ULD_TYPE_CODES.any { type -> normalized.matches(Regex("^$type[A-Z0-9]{4,}$", RegexOption.IGNORE_CASE)) }) {
        return ScanCodeType.ULD
    }
    if (code.matches(Regex("^(SC|SEAL)[- ]?[A-Z0-9]{3,}$", RegexOption.IGNORE_CASE))) {
        return ScanCodeType.SEAL
    }
    if (code.matches(Regex("^\\d{3}-?\\d{7,8}$", RegexOption.IGNORE_CASE)) || code.matches(Regex("^[A-Z0-9][A-Z0-9-]{3,}$", RegexOption.IGNORE_CASE))) {
        return ScanCodeType.AIR_WAYBILL
    }
    return ScanCodeType.UNKNOWN
}

private val ULD_TYPE_CODES = setOf(
    "PMC", "PAH", "PAG", "PAJ", "AAY", "AAZ", "AAD", "PIP", "AMP", "AMJ", "PMH",
)

// ------------------------------------------------------------------
// API result types shared by GatewayScanningService / ScanningService
// ------------------------------------------------------------------

/** Common API result shape for scanning endpoints. */
@Serializable
data class ScanApiResult<T>(
    val statusCode: Int,
    val body: T? = null,
    val error: String? = null,
) {
    val isSuccessful: Boolean get() = statusCode in 200..299
}

/** Server error envelope returned on 4xx/5xx responses. */
@Serializable
data class ScanApiError(
    val error: String? = null,
    val message: String? = null,
) {
    val messageOrError: String? get() = message ?: error
}

/**
 * Server response for a piece scan. Prefer [ScanPieceResult] for UI binding;
 * this type matches the legacy shape used by the gateway service + outbox sender.
 */
@Serializable
data class ScanPieceResponse(
    val success: Boolean = false,
    val message: String? = null,
    val pieceNumber: Int? = null,
    val awbNumber: String? = null,
    val mawbId: String? = null,
    val totalOnUld: Int? = null,
    val availablePieces: Int? = null,
    val error: String? = null,
    val warning: String? = null,
) {
    val isConfirmed: Boolean get() = success && !error.isNullOrBlank()
    val errorText: String? get() = error ?: message
}

/**
 * Server ULD record returned after creation / seal update.
 */
@Serializable
data class UldRecord(
    val id: String? = null,
    val uldNumber: String? = null,
    val uldType: String? = null,
    val sealNumber: String? = null,
    val status: String? = null,
)


/**
 * Single scan history entry persisted to secure storage.
 *
 * The controller stores these as plain data classes via a wrapper type alias
 * so serialization has a stable concrete shape.
 */
@Serializable
data class ScanHistoryEntryRecord(
    val actionId: String,
    val scannedCode: String,
    val status: String,
    val message: String?,
    val mawbId: String?,
    val serverUldId: String?,
    val localUldId: String?,
    val createdAtEpochMillis: Long,
)

/**
 * Convenience alias used by the controller and ScanContextStore.
 * The stored type is [ScanHistoryEntryRecord]; this alias keeps the existing
 * name visible in the controller without breaking serialization.
 */
typealias ScanHistoryEntry = ScanHistoryEntryRecord
