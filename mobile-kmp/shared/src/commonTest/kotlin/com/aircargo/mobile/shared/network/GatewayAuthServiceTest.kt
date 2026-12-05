package com.aircargo.mobile.shared.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class GatewayAuthServiceTest {
    @Test
    fun currentUserSendsBearerToken() = kotlinx.coroutines.test.runTest {
        var authorization: String? = null
        val client = HttpClient(MockEngine { request ->
            authorization = request.headers[HttpHeaders.Authorization]
            respond(
                content = """{"userId":"user-1","permissions":["CAN_SCAN_ULD"],"sites": []}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }) {
            expectSuccess = false
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
        val service = GatewayAuthService(client, "http://gateway.example.test/")

        val result = service.currentUser("mobile-access-token")
        client.close()

        assertEquals("Bearer mobile-access-token", authorization)
        assertEquals(200, result.statusCode)
        assertEquals("user-1", result.payload?.userId)
    }
}