package com.aircargo.mobile.shared.offline

import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings
import com.russhwolf.settings.Settings
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.AES

actual fun createPlatformPayloadCipher(): PayloadCipher = IosPayloadCipher()

@OptIn(ExperimentalSettingsImplementation::class)
private class IosPayloadCipher : PayloadCipher {
    private val keychain: Settings = KeychainSettings(service = KEYCHAIN_SERVICE)
    private val aesGcm = CryptographyProvider.Default.get(AES.GCM)

    override suspend fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray {
        val prefix = byteArrayOf(FORMAT_VERSION) + associatedData.size.toFourBytes() + associatedData
        return key().cipher().encrypt(prefix + plaintext)
    }

    override suspend fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray {
        val plaintext = key().cipher().decrypt(ciphertext)
        require(plaintext.size >= LENGTH_PREFIX_BYTES + 1) { "Invalid encrypted outbox payload" }
        require(plaintext[0] == FORMAT_VERSION) { "Unsupported encrypted payload version" }
        val prefixStart = 1
        val prefixEnd = prefixStart + LENGTH_PREFIX_BYTES
        val associatedDataSize = plaintext.copyOfRange(prefixStart, prefixEnd).toInt()
        require(associatedDataSize == associatedData.size) { "Outbox payload scope mismatch" }
        val payloadOffset = prefixEnd + associatedDataSize
        require(plaintext.size >= payloadOffset) { "Invalid encrypted outbox payload" }
        val storedAssociatedData = plaintext.copyOfRange(prefixEnd, payloadOffset)
        require(storedAssociatedData.contentEquals(associatedData)) { "Outbox payload scope mismatch" }
        return plaintext.copyOfRange(payloadOffset, plaintext.size)
    }

    private suspend fun key(): AES.GCM.Key {
        val stored = keychain.getStringOrNull(KEY_ALIAS)
        if (stored != null) {
            return aesGcm.keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, stored.decodeHex())
        }
        val generated = aesGcm.keyGenerator().generateKey()
        keychain.putString(KEY_ALIAS, generated.encodeToByteArray(AES.Key.Format.RAW).encodeHex())
        return generated
    }

    private companion object {
        const val KEYCHAIN_SERVICE = "com.aircargo.mobile.outbox-payload"
        const val KEY_ALIAS = "aes-gcm-key-v1"
        const val LENGTH_PREFIX_BYTES = 4
        const val FORMAT_VERSION: Byte = 1
    }
}

private fun Int.toFourBytes(): ByteArray = byteArrayOf(
    (this ushr 24).toByte(),
    (this ushr 16).toByte(),
    (this ushr 8).toByte(),
    this.toByte(),
)

private fun ByteArray.toInt(): Int =
    ((this[0].toInt() and 0xff) shl 24) or
        ((this[1].toInt() and 0xff) shl 16) or
        ((this[2].toInt() and 0xff) shl 8) or
        (this[3].toInt() and 0xff)

private fun ByteArray.encodeHex(): String = joinToString("") { byte ->
    (byte.toInt() and 0xff).toString(16).padStart(2, '0')
}

private fun String.decodeHex(): ByteArray {
    require(length % 2 == 0)
    return ByteArray(length / 2) { index ->
        substring(index * 2, index * 2 + 2).toInt(16).toByte()
    }
}