package com.aircargo.mobile.shared.network

import com.aircargo.mobile.shared.auth.AuthApiResult
import com.aircargo.mobile.shared.auth.AuthPayload
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable

interface AuthService {
    suspend fun login(email: String, password: String, totpCode: String?): AuthApiResult
    suspend fun currentUser(accessToken: String): AuthApiResult
    suspend fun refresh(refreshToken: String): AuthApiResult
    suspend fun heartbeat(accessToken: String): AuthApiResult
    suspend fun logout(accessToken: String, refreshToken: String): AuthApiResult
    suspend fun setupMfaEnrollment(enrollToken: String): AuthApiResult
    suspend fun enableMfaEnrollment(enrollToken: String, secret: String, totpCode: String): AuthApiResult
}

class GatewayAuthService(
    private val client: HttpClient,
    baseUrl: String,
) : AuthService {
    private val baseUrl = baseUrl.trimEnd('/')

    override suspend fun login(email: String, password: String, totpCode: String?): AuthApiResult =
        client.post("$baseUrl/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email, password, totpCode))
        }.asAuthResult()

    override suspend fun currentUser(accessToken: String): AuthApiResult =
        client.get("$baseUrl/api/auth/me") {
            bearerAuth(accessToken)
        }.asAuthResult()

    override suspend fun refresh(refreshToken: String): AuthApiResult =
        client.post("$baseUrl/api/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(refreshToken))
        }.asAuthResult()

    override suspend fun heartbeat(accessToken: String): AuthApiResult =
        client.get("$baseUrl/api/auth/heartbeat") {
            bearerAuth(accessToken)
        }.asAuthResult()

    override suspend fun logout(accessToken: String, refreshToken: String): AuthApiResult =
        client.post("$baseUrl/api/auth/logout") {
            bearerAuth(accessToken)
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(refreshToken))
        }.asAuthResult()

    override suspend fun setupMfaEnrollment(enrollToken: String): AuthApiResult =
        client.post("$baseUrl/api/auth/mfa/enroll/setup") {
            contentType(ContentType.Application.Json)
            setBody(EnrollmentRequest(enrollToken))
        }.asAuthResult()

    override suspend fun enableMfaEnrollment(
        enrollToken: String,
        secret: String,
        totpCode: String,
    ): AuthApiResult = client.post("$baseUrl/api/auth/mfa/enroll/enable") {
        contentType(ContentType.Application.Json)
        setBody(EnableEnrollmentRequest(enrollToken, secret, totpCode))
    }.asAuthResult()

    private suspend fun HttpResponse.asAuthResult(): AuthApiResult {
        val body = try {
            body<AuthPayload>()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        return AuthApiResult(status.value, body)
    }
}

@Serializable
private data class LoginRequest(
    val email: String,
    val password: String,
    val totpCode: String? = null,
)

@Serializable
private data class RefreshRequest(val refreshToken: String)

@Serializable
private data class EnrollmentRequest(val enrollToken: String)

@Serializable
private data class EnableEnrollmentRequest(
    val enrollToken: String,
    val secret: String,
    val totpCode: String,
)