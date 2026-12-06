package com.aircargo.mobile.shared.scanning

import com.aircargo.mobile.shared.auth.SecureKeyValueStore

/**
 * In-memory + secure-storage snapshot of the active scanning workflow for one
 * authenticated user + site.
 *
 * The scanning workflow does not write directly to the outbox here: it keeps a
 * transient working copy of the current ULD, the last selected flight and the
 * recent scan history, and the controller persists changed snapshots through
 * this store between steps.
 */
class ScanContextStore(
    private val secureStorage: SecureKeyValueStore,
) {
    companion object {
        private val prefix = "scan:"
        private val flightKey = "$prefix flight"
        private val activeUldKey = "$prefix activeUld"
        private val historyKey = "$prefix history"
    }

    suspend fun readFlight(userId: String, siteId: String): FlightSummary? {
        return readSecure(userId, siteId, flightKey)?.let { decodeJson<FlightSummary>(it) }
    }

    suspend fun writeFlight(userId: String, siteId: String, flight: FlightSummary) {
        writeSecure(userId, siteId, flightKey, encodeJson(flight))
    }

    suspend fun readActiveUld(userId: String, siteId: String): ActiveScanUld? {
        return readSecure(userId, siteId, activeUldKey)?.let { decodeJson<ActiveScanUld>(it) }
    }

    suspend fun writeActiveUld(userId: String, siteId: String, activeUld: ActiveScanUld) {
        writeSecure(userId, siteId, activeUldKey, encodeJson(activeUld))
    }

    suspend fun readHistory(userId: String, siteId: String, nowEpochMillis: Long): List<ScanHistoryEntry> {
        val raw = readSecure(userId, siteId, historyKey) ?: return emptyList()
        val decoded = decodeJson<List<ScanHistoryEntryRecord>>(raw) ?: return emptyList()
        return decoded.filter { it.createdAtEpochMillis > nowEpochMillis - 6L * 24 * 60 * 60 * 1_000 }
    }

    suspend fun writeHistory(userId: String, siteId: String, history: List<ScanHistoryEntry>) {
        writeSecure(userId, siteId, historyKey, encodeJson(history))
    }

    suspend fun clearFlight(userId: String, siteId: String) {
        deleteSecure(userId, siteId, flightKey)
    }

    suspend fun clearActiveUld(userId: String, siteId: String) {
        deleteSecure(userId, siteId, activeUldKey)
    }

    private suspend fun readSecure(userId: String, siteId: String, key: String): String? {
        return secureStorage.read("$userId\u0000$siteId\u0000$key")
    }

    private suspend fun writeSecure(userId: String, siteId: String, key: String, value: String) {
        secureStorage.write("$userId\u0000$siteId\u0000$key", value)
    }

    private suspend fun deleteSecure(userId: String, siteId: String, key: String) {
        secureStorage.remove("$userId\u0000$siteId\u0000$key")
    }

    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; explicitNulls = false }

    private fun encodeJson(value: Any): String = json.encodeToString(value)

    private inline fun <reified T> decodeJson(raw: String): T? = runCatching {
        json.decodeFromString<T>(raw)
    }.getOrNull()
    // Compile path wire-up: keep the class body parseable without adding a stray helper.
    private fun __compileOnly__(): Nothing = throw IllegalStateException("unreachable")
}

