package com.aircargo.mobile.shared.scanning

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException

class GatewayScanningService(
    private val client: HttpClient,
    baseUrl: String,
) : ScanningService {
    private val baseUrl = baseUrl.trimEnd('/')

    override suspend fun flights(accessToken: String): ScanApiResult<List<FlightSummary>> =
        client.get("$baseUrl/api/flights/list") {
            bearerAuth(accessToken)
        }.asScanResult()

    override suspend fun createUld(
        accessToken: String,
        command: UldCreateCommand,
        idempotencyKey: String,
    ): ScanApiResult<UldRecord> = client.post("$baseUrl/api/ulds") {
        bearerAuth(accessToken)
        header(IDEMPOTENCY_HEADER, idempotencyKey)
        contentType(ContentType.Application.Json)
        setBody(command)
    }.asScanResult()

    override suspend fun updateSeal(
        accessToken: String,
        command: UldSealUpdateCommand,
    ): ScanApiResult<UldRecord> = client.patch("$baseUrl/api/ulds/${command.uldId}") {
        bearerAuth(accessToken)
        contentType(ContentType.Application.Json)
        setBody(mapOf("sealNumber" to command.sealNumber))
    }.asScanResult()

    override suspend fun lookup(
        accessToken: String,
        code: String,
        uldId: String?,
    ): ScanApiResult<ScanLookup> = client.get("$baseUrl/api/scan/lookup") {
        bearerAuth(accessToken)
        parameter("code", code)
        if (uldId != null) parameter("uldId", uldId)
    }.asScanResult()

    override suspend fun scanPiece(
        accessToken: String,
        command: ScanPieceCommand,
        idempotencyKey: String,
    ): ScanApiResult<ScanPieceResponse> = client.post("$baseUrl/api/scan/piece") {
        bearerAuth(accessToken)
        header(IDEMPOTENCY_HEADER, idempotencyKey)
        contentType(ContentType.Application.Json)
        setBody(command)
    }.asScanResult()

    override suspend fun undoLastPiece(
        accessToken: String,
        uldId: String,
        mawbId: String,
    ): ScanApiResult<Boolean> {
        val response = client.delete("$baseUrl/api/scan/piece/last") {
            bearerAuth(accessToken)
            parameter("uldId", uldId)
            parameter("mawbId", mawbId)
        }
        if (response.status.value !in 200..299) {
            return ScanApiResult(response.status.value, error = response.errorMessage())
        }
        return ScanApiResult(response.status.value, body = true)
    }

    private suspend inline fun <reified T> HttpResponse.asScanResult(): ScanApiResult<T> {
        if (status.value !in 200..299) {
            return ScanApiResult(status.value, error = errorMessage())
        }
        val responseBody = try {
            body<T>()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return ScanApiResult(status.value, error = "The server returned an unreadable response")
        }
        return ScanApiResult(status.value, body = responseBody)
    }

    private suspend fun HttpResponse.codecScanApiError(): ScanApiError? {
        return try {
            body<ScanApiError>()
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun HttpResponse.errorMessage(): String {
        val apiError = codecScanApiError()
        return apiError?.messageOrError ?: "Request failed (${status.value})"
    }

    private companion object {
        const val IDEMPOTENCY_HEADER = "Idempotency-Key"
    }
}