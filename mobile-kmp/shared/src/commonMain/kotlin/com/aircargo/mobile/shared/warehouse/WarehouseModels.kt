package com.aircargo.mobile.shared.warehouse

import com.aircargo.mobile.shared.wire.LenientDecimalStringSerializer
import kotlinx.serialization.Serializable

/**
 * Shared contracts for the AirCargo warehouse receipts.
 *
 * These mirror the Wire the backend emits from
 * [WarehouseReceiptDTO](https://github.com/aircargo-saas/aircargo-saas-Version1.4/blob/main/backend/aircargo-warehouse-service/src/main/java/com/aircargo/warehouseservice/application/dto/WarehouseReceiptDTO.java)
 * and [ReceiptPieceDTO](https://github.com/aircargo-saas/aircargo-saas-Version1.4/blob/main/backend/aircargo-warehouse-service/src/main/java/com/aircargo/warehouseservice/application/dto/ReceiptPieceDTO.java).
 *
 * ### Weight serialization
 *
 * Several weight fields are `BigDecimal` on the server and Jackson may encode
 * them as JSON numbers or JSON strings. To stay compatible without introducing
 * a custom serializer, the mobile contracts represent all weights as `String?`.
 * Tighten to `Double`/a typed weight type once the wire is confirmed stable and
 * always numeric.
 */
@Serializable
data class WarehouseReceipt(
    val id: String? = null,
    val airlineId: String? = null,
    val mawbId: String? = null,
    val mawbNumber: String? = null,
    val createdByUserId: String? = null,
    val gatewayCfs: String? = null,
    val shipperName: String? = null,
    val consigneeName: String? = null,
    val agentName: String? = null,
    val origin: String? = null,
    val destination: String? = null,
    val awbReportedPieces: Int? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val mawbWeightGreatest: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val shipperReportedWeight: String? = null,
    val startDatetime: String? = null,
    val receiptDate: String? = null,
    val cashOnly: Boolean? = null,
    val bookedInAcoms: Boolean? = null,
    val docsProvided: Boolean? = null,
    val customsCompleted: Boolean? = null,
    val preBuilt: Boolean? = null,
    val looseTender: Boolean? = null,
    val pieceCount: Int? = null,
    val dimFactorDom: Int? = null,
    val dimFactorIntl: Int? = null,
    val chargeableMethod: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val roundUpKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val roundUpLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val minChargeableKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val minChargeableLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val actualWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val actualWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableWeightKg: String? = null,
    val shipperComment: String? = null,
    val observations: String? = null,
    val remarks: String? = null,
    val createdByName: String? = null,
    val deliveredByName: String? = null,
    val deliveredByIdNum: String? = null,
    val deliveredByIdDocUrl: String? = null,
    val deliveredBySigUrl: String? = null,
    val receivedByName: String? = null,
    val receivedByIdNum: String? = null,
    val receivedByIdDocUrl: String? = null,
    val receivedBySigUrl: String? = null,
    val brokerName: String? = null,
    val brokerIdNum: String? = null,
    val brokerIdDocUrl: String? = null,
    val brokerSigUrl: String? = null,
    val receiptDocUrl: String? = null,
    val dockSignature: String? = null,
    val supportingDocs: String? = null,
    val hawbId: String? = null,
    val printName: String? = null,
    val excelData: ByteArray? = null,
    val pdfData: ByteArray? = null,
    val correctionOfId: String? = null,
    val correctionNumber: Int? = null,
    val superseded: Boolean? = null,
    val correctionReason: String? = null,
    val correctedByName: String? = null,
    val status: String? = null,
    val driverSignatures: String? = null,
    val operationalChecks: String? = null,
    val coldChain: String? = null,
    val duaNumber: String? = null,
    val receivedTempC: String? = null,
    val coldChainOk: Boolean? = null,
    val sealNumber: String? = null,
    val dockBay: String? = null,
    val pieces: List<ReceiptPiece> = emptyList(),
    val createdAt: String? = null,
    val updatedAt: String? = null,
) {
    /** Derived chargeable pounds for the whole receipt, if known. */
    val chargeableLbs: String?
        get() = chargeableWeightLbs

    /** Derived chargeable kilograms for the whole receipt, if known. */
    val chargeableKg: String?
        get() = chargeableWeightKg

    /** Human label for the receipt lifecycle stage. */
    val stageLabel: String
        get() = when (status?.uppercase()) {
            "DRAFT" -> "Borrador"
            "EMITTED" -> "Emitido"
            else -> status ?: "Sin estatus"
        }
}

/**
 * Reservation checklist included in the receipt payload as booleans.
 */
@Serializable
data class ReceiptReservationFlags(
    val cashOnly: Boolean = false,
    val bookedInAcoms: Boolean = false,
    val docsProvided: Boolean = false,
    val customsCompleted: Boolean = false,
    val preBuilt: Boolean = false,
    val looseTender: Boolean = false,
)

/**
 * Reserved fields exposed by the backend form configuration.
 * Null means "not answered yet" in the mobile form model, not "disabled".
 */
@Serializable
data class ReceiptFormConfig(
    val sealNumberEnabled: Boolean = false,
    val dockBayEnabled: Boolean = false,
    val updatedBy: String? = null,
    val updatedAt: String? = null,
) {
    /** Whether the mobile form should show the seal-number field. */
    val showsSealNumber: Boolean get() = sealNumberEnabled

    /** Whether the mobile form should show the dock-bay field. */
    val showsDockBay: Boolean get() = dockBayEnabled
}

/**
 * Payload the mobile app sends when posting a receipt.
 *
 * This is intentionally a subset of [WarehouseReceipt] focused on what the
 * mobile tablet UI collects. The backend contract accepts the full DTO, so the
 * app can later expand this record without changing the wire shape.
 */
@Serializable
data class WarehouseReceiptPayload(
    val airlineId: String? = null,
    val mawbId: String? = null,
    val mawbNumber: String? = null,
    val gatewayCfs: String? = null,
    val shipperName: String? = null,
    val consigneeName: String? = null,
    val agentName: String? = null,
    val origin: String? = null,
    val destination: String? = null,
    val awbReportedPieces: Int? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val mawbWeightGreatest: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val shipperReportedWeight: String? = null,
    val startDatetime: String? = null,
    val receiptDate: String? = null,
    val cashOnly: Boolean? = null,
    val bookedInAcoms: Boolean? = null,
    val docsProvided: Boolean? = null,
    val customsCompleted: Boolean? = null,
    val preBuilt: Boolean? = null,
    val looseTender: Boolean? = null,
    val dimFactorDom: Int? = null,
    val dimFactorIntl: Int? = null,
    val chargeableMethod: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val roundUpKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val roundUpLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val minChargeableKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val minChargeableLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val actualWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val actualWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableWeightKg: String? = null,
    val shipperComment: String? = null,
    val observations: String? = null,
    val remarks: String? = null,
    val createdByName: String? = null,
    val deliveredByName: String? = null,
    val deliveredByIdNum: String? = null,
    val deliveredByIdDocUrl: String? = null,
    val deliveredBySigUrl: String? = null,
    val receivedByName: String? = null,
    val receivedByIdNum: String? = null,
    val receivedByIdDocUrl: String? = null,
    val receivedBySigUrl: String? = null,
    val brokerName: String? = null,
    val brokerIdNum: String? = null,
    val brokerIdDocUrl: String? = null,
    val brokerSigUrl: String? = null,
    val receiptDocUrl: String? = null,
    val dockSignature: String? = null,
    val supportingDocs: String? = null,
    val hawbId: String? = null,
    val printName: String? = null,
    val correctionOfId: String? = null,
    val correctionNumber: Int? = null,
    val superseded: Boolean? = null,
    val correctionReason: String? = null,
    val correctedByName: String? = null,
    val status: String? = null,
    val driverSignatures: String? = null,
    val operationalChecks: String? = null,
    val coldChain: String? = null,
    val duaNumber: String? = null,
    val receivedTempC: String? = null,
    val coldChainOk: Boolean? = null,
    val sealNumber: String? = null,
    val dockBay: String? = null,
    val pieces: List<ReceiptPiecePayload> = emptyList(),
    val createdAt: String? = null,
    val updatedAt: String? = null,
) {
    companion object {
        /** The default lifecycle status the server assigns to a fresh receipt. */
        const val DEFAULT_STATUS = "EMITTED"
    }
}

/**
 * One physical piece/box inside a receipt row (mobile-relevant subset).
 */
@Serializable
data class ReceiptPiece(
    val id: String? = null,
    val receiptId: String? = null,
    val hawbId: String? = null,
    val pieceNumber: Int? = null,
    val pieces: Int? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val lengthIn: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val widthIn: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val heightIn: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val scaleWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val scaleWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val dimWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val dimWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableKg: String? = null,
) {
    /** Total scale pounds for this line, including the "pieces" multiplier. */
    val totalScaleLbs: String?
        get() = scaleWeightLbs

    /** Total scale kilograms for this line. */
    val totalScaleKg: String?
        get() = scaleWeightKg
}

/**
 * Piece payload used when appending or editing a receipt piece on mobile.
 */
@Serializable
data class ReceiptPiecePayload(
    val hawbId: String? = null,
    val pieceNumber: Int? = null,
    val pieces: Int? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val lengthIn: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val widthIn: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val heightIn: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val scaleWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val scaleWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val dimWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val dimWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableKg: String? = null,
)

/**
 * Paginated list envelope used by the warehouse receipts listing endpoint.
 *
 * Matches [PageResponse](https://github.com/aircargo-saas/aircargo-saas-Version1.4/blob/main/backend/aircargo-common/src/main/java/com/aircargo/common/dto/PageResponse.java).
 */
@Serializable
data class PageResponse<T>(
    val content: List<T> = emptyList(),
    val page: Int = 0,
    val size: Int = 0,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val first: Boolean = false,
    val last: Boolean = false,
) {
    /** Convenience: is there a next page to request? */
    val hasNextPage: Boolean get() = !last && page + 1 < totalPages

    /** Convenience: is there a previous page to request? */
    val hasPreviousPage: Boolean get() = !first && page > 0

    /** Estimated number of pages, capped for UI pagination controls. */
    val visiblePageCount: Int get() = maxOf(totalPages, if (content.isEmpty()) 0 else page + 1)
}
