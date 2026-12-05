package com.aircargo.mobile.shared.offline

interface PayloadCipher {
    suspend fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray
    suspend fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray
}

expect fun createPlatformPayloadCipher(): PayloadCipher