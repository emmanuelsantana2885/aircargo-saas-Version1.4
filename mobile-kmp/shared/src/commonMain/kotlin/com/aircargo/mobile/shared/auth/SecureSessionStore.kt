package com.aircargo.mobile.shared.auth

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

interface SecureKeyValueStore {
    suspend fun read(key: String): String?
    suspend fun write(key: String, value: String)
    suspend fun remove(key: String)
}

class SecureSessionStore(
    private val secureKeyValueStore: SecureKeyValueStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun read(): MobileSession? {
        val encoded = secureKeyValueStore.read(SESSION_KEY) ?: return null
        return try {
            val session = json.decodeFromString<MobileSession>(encoded)
            if (session.accessToken.isBlank() || session.refreshToken.isBlank() || session.userId.isBlank()) {
                secureKeyValueStore.remove(SESSION_KEY)
                null
            } else {
                session
            }
        } catch (_: SerializationException) {
            secureKeyValueStore.remove(SESSION_KEY)
            null
        } catch (_: IllegalArgumentException) {
            secureKeyValueStore.remove(SESSION_KEY)
            null
        }
    }

    suspend fun write(session: MobileSession) {
        secureKeyValueStore.write(SESSION_KEY, json.encodeToString(session))
    }

    suspend fun clear() {
        secureKeyValueStore.remove(SESSION_KEY)
    }

    private companion object {
        const val SESSION_KEY = "aircargo.auth.session.v1"
    }
}