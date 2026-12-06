package com.aircargo.mobile.shared.warehouse

import com.aircargo.mobile.shared.scanning.FlightSummary

/**
 * Result envelope for warehouse and ULD calls.
 *
 * Mirrors the scanning envelope so screens handle failures the same way:
 * HTTP status plus a human-readable message already extracted from the
 * backend's `{error|message}` body.
 */
data class WarehouseApiResult<T>(
    val status: Int,
    val body: T? = null,
    val error: String? = null,
) {
    val isSuccessful: Boolean get() = status in 200..299 && error == null
}

/**
 * Read/write surface the tablet needs from the warehouse and ULD services.
 *
 * Trips through the gateway, so routes are the browser-facing ones
 * (`/api/receipts`, `/api/warehouse/receipts/emit`, `/api/ulds`, ...).
 */
interface WarehouseService {
    suspend fun flights(accessToken: String): WarehouseApiResult<List<FlightSummary>>
    suspend fun mawbs(accessToken: String): WarehouseApiResult<List<MawbSummary>>
    suspend fun receipts(accessToken: String): WarehouseApiResult<List<WarehouseReceipt>>
    suspend fun receiptFormConfig(accessToken: String): WarehouseApiResult<ReceiptFormConfig>
    suspend fun emitReceipt(
        accessToken: String,
        payload: WarehouseReceiptPayload,
        idempotencyKey: String,
    ): WarehouseApiResult<WarehouseReceipt>

    suspend fun ulds(accessToken: String, flightId: String?): WarehouseApiResult<List<Uld>>
    suspend fun createUld(
        accessToken: String,
        payload: UldCreatePayload,
        idempotencyKey: String,
    ): WarehouseApiResult<Uld>

    suspend fun updateUld(
        accessToken: String,
        uldId: String,
        payload: UldUpdatePayload,
    ): WarehouseApiResult<Uld>

    suspend fun uldTypeConfigs(accessToken: String, airlineId: String?): WarehouseApiResult<List<UldTypeConfig>>
    suspend fun uldTypeCatalog(accessToken: String): WarehouseApiResult<List<UldTypeCatalogEntry>>
}
