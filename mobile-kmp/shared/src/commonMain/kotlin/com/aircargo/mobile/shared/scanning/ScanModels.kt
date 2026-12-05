package com.aircargo.mobile.shared.scanning

import com.aircargo.mobile.shared.auth.SecureKeyValueStore
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class FlightSummary(
    val id: String,
    val airlineId: String? = null,
    val flightNumber: String = "",
    val origin: String = "",
    val destination: String = "",
    val flightDate: String = "",
    val status: String = "",
) {
    val displayName: String
        get() = "$flightNumber · $origin → $destination · $flightDate"
}

@Serializable
data class UldRecord(
    val id: String,
    val airlineId: String? = null,
    val flightId: String? = null,
    val uldNumber: String = "",
    val uldType: String? = null,
    val sealNumber: String? = null,
)

@Serializable
data class UldCreateCommand(
    val airlineId: String? = null,
    val flightId: String,
    val uldNumber: String,
    val uldType: String,
    val sealNumber: String,
    val status: String = "OPEN",
    val skipOperatorValidation: Boolean = true,
)

@Serializable
data class UldSealUpdateCommand(
    val uldId: String,
    val sealNumber: String,
)

@Serializable
data class ScanPieceCommand(
    val uldId: String? = null,
    val awbNumber: String,
    val source: String = "BARCODE",
    val hawbNumber: String? = null,
)

@Serializable
data class ScanLookup(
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
)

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
)

@Serializable
data class ScanApiError(
    val error: String? = null,
    val message: String? = null,
)

data class ScanApiResult<T>(
    val statusCode: Int,
    val body: T? = null,
    val error: String? = null,
) {
    val isSuccessful: Boolean get() = statusCode in 200..299
}

enum class ScanStep { ULD, SEAL, PIECE }

enum class ScanCodeType { ULD, SEAL, AIR_WAYBILL, UNKNOWN }

@Serializable
data class ActiveScanUld(
    val serverUldId: String? = null,
    val localUldId: String? = null,
    val uldNumber: String,
    val uldType: String,
    val flightId: String? = null,
    val sealNumber: String? = null,
    val createActionId: String? = null,
    val sealActionId: String? = null,
)

@Serializable
data class ScanHistoryEntry(
    val actionId: String,
    val scannedCode: String,
    val status: String,
    val message: String,
    val mawbId: String? = null,
    val pieceNumber: Int? = null,
    val serverUldId: String? = null,
    val localUldId: String? = null,
    val createdAtEpochMillis: Long = 0,
)

fun classifyScanCode(rawCode: String): ScanCodeType {
    val code = rawCode.trim().uppercase()
    if (code.isEmpty()) return ScanCodeType.UNKNOWN
    val normalized = code.replace("-", "").replace(" ", "")
    if (ULD_TYPE_CODES.any { type -> normalized.matches(Regex("^$type[A-Z0-9]{4,}$")) }) {
        return ScanCodeType.ULD
    }
    if (code.matches(Regex("^(SC|SEAL)[-\\s]?[A-Z0-9]{3,}$"))) {
        return ScanCodeType.SEAL
    }
    if (code.matches(Regex("^\\d{3}-?\\d{7,8}$")) || code.matches(Regex("^[A-Z0-9][A-Z0-9-]{3,}$"))) {
        return ScanCodeType.AIR_WAYBILL
    }
    return ScanCodeType.UNKNOWN
}

private val ULD_TYPE_CODES = setOf("PMC", "PAH", "PAG", "PAJ", "AAY", "AAZ", "AAD", "PIP", "AMP", "AMJ", "PMH")

class ScanContextStore(
    private val secureKeyValueStore: SecureKeyValueStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun readFlight(ownerUserId: String, siteId: String): FlightSummary? =
        read("flight.$ownerUserId.$siteId")

    suspend fun writeFlight(ownerUserId: String, siteId: String, flight: FlightSummary) {
        write("flight.$ownerUserId.$siteId", flight)
    }

    suspend fun clearFlight(ownerUserId: String, siteId: String) {
        secureKeyValueStore.remove(key("flight.$ownerUserId.$siteId"))
    }

    suspend fun readActiveUld(ownerUserId: String, siteId: String): ActiveScanUld? =
        read("active-uld.$ownerUserId.$siteId")

    suspend fun writeActiveUld(ownerUserId: String, siteId: String, uld: ActiveScanUld) {
        write("active-uld.$ownerUserId.$siteId", uld)
    }

    suspend fun clearActiveUld(ownerUserId: String, siteId: String) {
        secureKeyValueStore.remove(key("active-uld.$ownerUserId.$siteId"))
    }

    suspend fun readHistory(ownerUserId: String, siteId: String, now: Long): List<ScanHistoryEntry> {
        val entries = read<List<ScanHistoryEntry>>("history.$ownerUserId.$siteId").orEmpty()
            .filter { now - it.createdAtEpochMillis <= HISTORY_RETENTION_MILLIS }
            .takeLast(MAX_HISTORY_ENTRIES)
        writeHistory(ownerUserId, siteId, entries)
        return entries
    }

    suspend fun writeHistory(ownerUserId: String, siteId: String, entries: List<ScanHistoryEntry>) {
        write("history.$ownerUserId.$siteId", entries.takeLast(MAX_HISTORY_ENTRIES))
    }

    private suspend inline fun <reified T> read(contextKey: String): T? {
        val encoded = secureKeyValueStore.read(key(contextKey)) ?: return null
        return try {
            json.decodeFromString<T>(encoded)
        } catch (_: Exception) {
            secureKeyValueStore.remove(key(contextKey))
            null
        }
    }

    private suspend inline fun <reified T> write(contextKey: String, value: T) {
        secureKeyValueStore.write(key(contextKey), json.encodeToString(value))
    }

    private fun key(contextKey: String) = "aircargo.scan.$contextKey.v1"

    private companion object {
        const val MAX_HISTORY_ENTRIES = 50
        const val HISTORY_RETENTION_MILLIS = 6L * 24 * 60 * 60 * 1_000
    }
}