package com.aircargo.mobile.shared.warehouse

import com.aircargo.mobile.shared.wire.LenientDecimalStringSerializer
import kotlinx.serialization.Serializable

/**
 * Mobile-facing view of a MAWB (master air waybill).
 *
 * Mirrors the subset of `MawbDTO` the tablet receipt form needs to seed itself:
 * shipment parties, route, pieces, weights, commodity and the reservation
 * flags the warehouse operator confirms at reception.
 */
@Serializable
data class MawbSummary(
    val id: String? = null,
    val airlineId: String? = null,
    val flightId: String? = null,
    val awbNumber: String = "",
    val shipperName: String? = null,
    val consigneeName: String? = null,
    val origin: String? = null,
    val destination: String? = null,
    val pieces: Int? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val reportedWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val chargeableWeightKg: String? = null,
    val commodityType: String? = null,
    val status: String? = null,
    val cashOnly: Boolean? = null,
    val bookedInAcoms: Boolean? = null,
    val docsProvided: Boolean? = null,
    val customsCompleted: Boolean? = null,
    val preBuilt: Boolean? = null,
    val looseTender: Boolean? = null,
    val notes: String? = null,
) {
    /** Primary label used across the UI; falls back to the id for legacy rows. */
    val displayName: String get() = awbNumber.ifBlank { id ?: "MAWB" }

    /** `SDQ → MIA` when both endpoints are known. */
    val routeLabel: String?
        get() = if (origin.isNullOrBlank() || destination.isNullOrBlank()) null else "$origin → $destination"

    /** True once the warehouse has already emitted a receipt for this MAWB. */
    val isReceived: Boolean get() = status?.uppercase() == "RECEIVED"
}
