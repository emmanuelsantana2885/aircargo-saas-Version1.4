package com.aircargo.mobile.shared.warehouse

import com.aircargo.mobile.shared.scanning.FlightSummary
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

class GatewayWarehouseService(
    private val client: HttpClient,
    baseUrl: String,
) : WarehouseService {
    private val baseUrl = baseUrl.trimEnd('/')

    override suspend fun flights(accessToken: String): WarehouseApiResult<List<FlightSummary>> =
        client.get("$baseUrl/api/flights/list") {
            bearerAuth(accessToken)
        }.asResult()

    override suspend fun mawbs(accessToken: String): WarehouseApiResult<List<MawbSummary>> =
        client.get("$baseUrl/api/mawbs") {
            bearerAuth(accessToken)
        }.asResult()

    override suspend fun receipts(accessToken: String): WarehouseApiResult<List<WarehouseReceipt>> =
        client.get("$baseUrl/api/receipts") {
            bearerAuth(accessToken)
        }.asResult()

    override suspend fun receiptFormConfig(accessToken: String): WarehouseApiResult<ReceiptFormConfig> =
        client.get("$baseUrl/api/receipt-form-config") {
            bearerAuth(accessToken)
        }.asResult()

    override suspend fun emitReceipt(
        accessToken: String,
        payload: WarehouseReceiptPayload,
        idempotencyKey: String,
    ): WarehouseApiResult<WarehouseReceipt> = client.post("$baseUrl/api/warehouse/receipts/emit") {
        bearerAuth(accessToken)
        header(IDEMPOTENCY_HEADER, idempotencyKey)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }.asResult()

    override suspend fun ulds(
        accessToken: String,
        flightId: String?,
    ): WarehouseApiResult<List<Uld>> = client.get("$baseUrl/api/ulds") {
        bearerAuth(accessToken)
        if (!flightId.isNullOrBlank()) parameter("flightId", flightId)
    }.asResult()

    override suspend fun createUld(
        accessToken: String,
        payload: UldCreatePayload,
        idempotencyKey: String,
    ): WarehouseApiResult<Uld> = client.post("$baseUrl/api/ulds") {
        bearerAuth(accessToken)
        header(IDEMPOTENCY_HEADER, idempotencyKey)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }.asResult()

    override suspend fun updateUld(
        accessToken: String,
        uldId: String,
        payload: UldUpdatePayload,
    ): WarehouseApiResult<Uld> = client.put("$baseUrl/api/ulds/$uldId") {
        bearerAuth(accessToken)
        contentType(ContentType.Application.Json)
        setBody(payload)
    }.asResult()

    override suspend fun uldTypeConfigs(
        accessToken: String,
        airlineId: String?,
    ): WarehouseApiResult<List<UldTypeConfig>> = client.get("$baseUrl/api/uld-type-config") {
        bearerAuth(accessToken)
        if (!airlineId.isNullOrBlank()) parameter("airlineId", airlineId)
    }.asResult()

    override suspend fun uldTypeCatalog(
        accessToken: String,
    ): WarehouseApiResult<List<UldTypeCatalogEntry>> = client.get("$baseUrl/api/uld-type-catalog") {
        bearerAuth(accessToken)
        parameter("activeOnly", true)
    }.asResult()

    private suspend inline fun <reified T> HttpResponse.asResult(): WarehouseApiResult<T> {
        if (status.value !in 200..299) {
            return WarehouseApiResult(status.value, error = errorMessage())
        }
        val responseBody = try {
            body<T>()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return WarehouseApiResult(status.value, error = "The server returned an unreadable response")
        }
        return WarehouseApiResult(status.value, body = responseBody)
    }

    private suspend fun HttpResponse.errorMessage(): String {
        val apiError = try {
            body<ApiError>()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        return apiError?.messageOrError ?: "Request failed (${status.value})"
    }

    @Serializable
    private data class ApiError(
        val error: String? = null,
        val message: String? = null,
    ) {
        val messageOrError: String? get() = message ?: error
    }

    private companion object {
        const val IDEMPOTENCY_HEADER = "Idempotency-Key"
    }
}
