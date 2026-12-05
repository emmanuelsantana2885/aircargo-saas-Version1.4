package com.aircargo.mobile.shared.security

import com.aircargo.mobile.shared.auth.SecureKeyValueStore
import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings
import com.russhwolf.settings.Settings

@OptIn(ExperimentalSettingsImplementation::class)
class IosSecureKeyValueStore : SecureKeyValueStore {
    private val settings: Settings = KeychainSettings(service = KEYCHAIN_SERVICE)

    override suspend fun read(key: String): String? = settings.getStringOrNull(key)

    override suspend fun write(key: String, value: String) {
        settings.putString(key, value)
    }

    override suspend fun remove(key: String) {
        settings.remove(key)
    }

    private companion object {
        const val KEYCHAIN_SERVICE = "com.aircargo.mobile.secure-session"
    }
}