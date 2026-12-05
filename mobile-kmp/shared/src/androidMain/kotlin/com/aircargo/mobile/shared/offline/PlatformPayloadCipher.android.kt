package com.aircargo.mobile.shared.offline

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

actual fun createPlatformPayloadCipher(): PayloadCipher = AndroidPayloadCipher()

private class AndroidPayloadCipher : PayloadCipher {
    override suspend fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray =
        withContext(Dispatchers.IO) {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey())
            cipher.updateAAD(byteArrayOf(FORMAT_VERSION) + associatedData)
            byteArrayOf(FORMAT_VERSION) + cipher.iv + cipher.doFinal(plaintext)
        }

    override suspend fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray =
        withContext(Dispatchers.IO) {
            require(ciphertext.size > ENVELOPE_LENGTH + TAG_LENGTH_BYTES)
            require(ciphertext[0] == FORMAT_VERSION) { "Unsupported encrypted payload version" }
            val iv = ciphertext.copyOfRange(1, ENVELOPE_LENGTH)
            val encrypted = ciphertext.copyOfRange(ENVELOPE_LENGTH, ciphertext.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            cipher.updateAAD(byteArrayOf(FORMAT_VERSION) + associatedData)
            cipher.doFinal(encrypted)
        }

    private fun encryptionKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "aircargo-mobile-outbox-payload-v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val FORMAT_VERSION: Byte = 1
        const val IV_LENGTH = 12
        const val ENVELOPE_LENGTH = 1 + IV_LENGTH
        const val TAG_LENGTH_BITS = 128
        const val TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8
    }
}