package com.aircargo.mobile.shared.warehouse

import com.aircargo.mobile.shared.wire.LenientDecimalStringSerializer
import kotlinx.serialization.Serializable

/**
 * Minimal typed lookup table that resolves a fallback default weight config
 * for a given ULD type. This is shared so the current ULD type can be mapped
 * to a known default without requiring a full [UldTypeConfig] fetch in every
 * workflow step.
 */
object UldTypeConfigCache {
    fun getConfigFor(uldType: String?): UldTypeConfig = UldTypeConfig(
        uldType = uldType ?: "",
        defaultTareLbs = "270",
        maxGrossLbs = "1587.57",
    )
}

/**
 * Shared ULD contracts for the AirCargo mobile app.
 *
 * These mirror the backend DTOs in `aircargo-uld-service`:
 * `UldDTO`, `UldAwbDTO`, `UldTypeConfigDTO` and `UldTypeCatalogDTO`.
 *
 * ### Weight serialization
 *
 * Like the warehouse contracts, ULD weights (`BigDecimal` on the server) are
 * represented as `String?` here until the JSON wire is confirmed to be always
 * numeric. Jackson may emit numbers or quoted strings depending on the value.
 */
@Serializable
data class Uld(
    val id: String? = null,
    val airlineId: String? = null,
    val flightId: String? = null,
    val uldNumber: String = "",
    val uldType: String? = null,
    val position: String? = null,
    val config: String? = null,
    val sealNumber: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val tareLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val grossWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val netWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val tareKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val grossWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val netWeightKg: String? = null,
    val status: String? = null,
    val builtAt: String? = null,
    val loadedAt: String? = null,
    val notes: String? = null,
    val destination: String? = null,
    val loadedBy: String? = null,
    val weighedBy: String? = null,
    val confirmedWith: String? = null,
    val completedAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val awbs: List<UldAwb> = emptyList(),
    /** Flight this ULD was dispatched against (recovery use case). */
    val dispatchedFlightId: String? = null,
    /** Status before dispatch, for restoring on recovery. */
    val statusBeforeDispatch: String? = null,
) {
    val effectiveUldType: String
        get() = uldType?.uppercase() ?: uldNumber.take(3).uppercase()

    val statusLabel: String
        get() = UldStatus.of(status?.uppercase() ?: UldStatus.OPEN.name).displayName

    /** Max gross weight (lbs) configured for this ULD type, when known. */
    val maxGrossLbs: Double?
        get() = UldTypeConfigCache.getConfigFor(uldType).maxGross

    /** Default tare (lbs) configured for this ULD type, when known. */
    val defaultTareLbs: Double?
        get() = UldTypeConfigCache.getConfigFor(uldType).defaultTare

    /**
     * Weight percentage against the configured max gross weight, if available.
     * Null when either side is unknown — never render a progress bar as "0%".
     */
    val volumePct: Int?
        get() {
            val gross = grossWeightLbs?.toDoubleOrNull() ?: return null
            val max = maxGrossLbs ?: return null
            if (max <= 0.0) return null
            return ((gross / max) * 100.0).toInt().coerceIn(0, 100)
        }

    companion object {
        /** Empty ULD used to seed a new creation form. */
        val EMPTY = Uld(
            uldNumber = "",
            uldType = UldType.PMC.name,
            status = UldStatus.OPEN.name,
        )
    }
}

/**
 * A MAWB/HAWB linked to a ULD. The backend stores `description` as a
 * `CommodityType`; on mobile we expose it as `commodityType` (nullable string)
 * because the catalog may not match the legacy enum exactly.
 */
@Serializable
data class UldAwb(
    val id: String? = null,
    val uldId: String? = null,
    val mawbId: String? = null,
    val mawbLabel: String? = null,
    val description: String? = null,
    val commodityType: String? = null,
    val destination: String? = null,
    val status: String? = null,
    val pieces: Int? = null,
    val piecesPct: Int? = null,
    val tempInbound: String? = null,
    val tempOutbound: String? = null,
    val hc: Boolean? = null,
    val comments: String? = null,
    val consumptionPallets: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val avgTimePerPieceSec: Int? = null,
    val lapseMinutes: String? = null,
    val pcsPerMin: String? = null,
    val operativeWorkedHours: String? = null,
    val earnedHours: String? = null,
    val createdAt: String? = null,
) {
    /** Friendly commodity label from the backend description, if available. */
    val commodityLabel: String
        get() = description ?: commodityType ?: "Sin clasificar"

    /** Percentage of pieces assigned against the ULD capacity. */
    val fillPct: Int
        get() = piecesPct ?: 0
}

/**
 * Default weight limits and notes per ULD type + airline.
 */
@Serializable
data class UldTypeConfig(
    val id: String? = null,
    val airlineId: String? = null,
    val uldType: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val defaultTareLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val maxGrossLbs: String? = null,
    val notes: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
) {
    /** Default tare in pounds, for pre-filling the ULD form. */
    val defaultTare: Double?
        get() = defaultTareLbs?.toDoubleOrNull()

    /** Max gross in pounds, for progress / validation. */
    val maxGross: Double?
        get() = maxGrossLbs?.toDoubleOrNull()

    companion object {
        val EMPTY: UldTypeConfig = UldTypeConfig()
    }
}

/**
 * Controllable catalog of ULD types (IATA codes + description).
 */
@Serializable
data class UldTypeCatalogEntry(
    val id: String? = null,
    val code: String = "",
    val description: String? = null,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: String? = null,
    val updatedAt: String? = null,
) {
    val codeUpper: String get() = code.trim().uppercase()
}

/**
 * Mobile-friendly creation payload for a ULD.
 *
 * The backend `UldDTO` accepts the full shape; this subset is what the tablet
 * form collects on first creation. Expand here when the mobile UI grows.
 */
@Serializable
data class UldCreatePayload(
    val airlineId: String? = null,
    val flightId: String = "",
    val uldNumber: String = "",
    val uldType: String = UldType.PMC.name,
    val sealNumber: String = "",
    val status: String = UldStatus.OPEN.name,
    val skipOperatorValidation: Boolean = true,
    val position: String? = null,
    val config: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val tareLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val grossWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val netWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val tareKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val grossWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val netWeightKg: String? = null,
    val notes: String? = null,
    val destination: String? = null,
    val loadedBy: String? = null,
    val weighedBy: String? = null,
    val confirmedWith: String? = null,
)

/**
 * Mobile-friendly update payload for a ULD (seal, operators, weight, etc.).
 */
@Serializable
data class UldUpdatePayload(
    val sealNumber: String? = null,
    val uldNumber: String? = null,
    val uldType: String? = null,
    val status: String? = null,
    val position: String? = null,
    val config: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val tareLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val grossWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val netWeightLbs: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val tareKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val grossWeightKg: String? = null,
    @Serializable(with = LenientDecimalStringSerializer::class)
    val netWeightKg: String? = null,
    val notes: String? = null,
    val destination: String? = null,
    val loadedBy: String? = null,
    val weighedBy: String? = null,
    val confirmedWith: String? = null,
    val skipOperatorValidation: Boolean? = null,
)

/**
 * Commodity code as it may arrive from a scanner or a free-text field.
 */
@Serializable
data class WireCommodity(
    val code: String = "",
    val label: String? = null,
) {
    val normalized: String get() = code.trim().uppercase()
    val isKnown: Boolean get() = CommodityType.fromString(normalized) != null
}

/**
 * Shared enums matching the backend exactly.
 *
 * The backend normalizes `uldType` to uppercase on input and validates it
 * against a dynamic catalog; `UldType` here only covers the legacy IATA codes
 * used by the tablet form as a starting set. `UldStatus` mirrors the backend
 * enum (6 values) and `PieceSource` mirrors the scan use case (2 values).
 */
enum class UldType(val displayName: String) {
    PMC("PMC"),
    PAH("PAH"),
    PAG("PAG"),
    PAJ("PAJ"),
    AAY("AAY"),
    AAZ("AAZ"),
    AAD("AAD"),
    PIP("PIP"),
    BULK("BULK"),
    AMP("AMP"),
    AMJ("AMJ");

    companion object {
        fun of(name: String?): UldType? = enumValueOfOrNull(name?.trim()?.uppercase())
    }
}

enum class UldStatus(val displayName: String) {
    OPEN("Abierto"),
    BUILT("Construido"),
    SEALED("Sello aplicado"),
    LOADED("Cargado"),
    OFFLOADED("Desembarcado"),
    LEFT_BEHIND("Quedó en destino");

    companion object {
        fun of(name: String?): UldStatus = enumValueOfOrNull(name?.trim()?.uppercase()) ?: OPEN
    }
}

enum class PieceSource(val displayName: String) {
    BARCODE("Código de barras"),
    MANUAL("Manual");

    companion object {
        fun of(name: String?): PieceSource? = enumValueOfOrNull(name?.trim()?.uppercase())
    }
}

enum class CommodityType(
    val displayNameEs: String,
    val displayNameEn: String = "",
) {
    DRY_CARGO("Carga seca", "Dry Cargo"),
    ELECTRONICS("Electrónica", "Electronics"),
    PERISHABLE("Perecible", "Perishable"),
    HIGH_VALUES("Alto valor", "High Values"),
    CIGARETTES("Cigarrillos", "Cigarettes"),
    SMALL_PACKAGES("Paquetes pequeños", "Small Packages"),
    WWEF("WWEF", "WWEF"),
    LIVE_PLANTS("Plantas vivas", "Live Plants"),
    GENERAL("General", "General"),
    COMAT("COMAT", "COMAT"),
    FCC("FCC", "FCC"),
    EMPTY_ULD("ULD vacío", "Empty ULD"),
    EMPTY_PALLET("Pallet vacío", "Empty Pallet"),
    RED_TAG("Etiqueta roja", "Red Tag"),
    EMPTY_BAGS("Bolso vacío", "Empty Bags"),
    NETS("Nets", "Nets"),
    SDQ_SDF("SDQ/SDF", "SDQ/SDF"),
    SDQ_MIA("SDQ/MIA", "SDQ/MIA");

    companion object {
        /**
         * Safe lookup from the string the backend may emit on the wire.
         * Returns null for unrecognized values so the UI can still render the
         * raw code instead of crashing.
         */
        fun fromString(code: String?): CommodityType? =
            enumValueOfOrNull(code?.trim()?.uppercase())
    }
}

/**
 * Like `enumValueOf` but returns `null` for unknown names instead of throwing.
 */
inline fun <reified T : Enum<T>> enumValueOfOrNull(name: String?): T? {
    if (name.isNullOrBlank()) return null
    return try {
        enumValueOf(name)
    } catch (_: IllegalArgumentException) {
        null
    }
}
