package com.cedre.companion.nativeapp

import org.junit.Assert.*
import org.junit.Test

class BackupCryptoTest {
    private val password get() = "synthetic-test-passphrase".toCharArray()

    @Test fun roundTripAndRandomizedEncryption() {
        val raw = "synthetic Arabic: مهمة".toByteArray()
        val first = BackupCrypto.encrypt(raw, password)
        val second = BackupCrypto.encrypt(raw, password)
        assertFalse(first.contentEquals(second))
        assertArrayEquals(raw, BackupCrypto.decrypt(first, password))
    }

    @Test fun wrongPasswordAndTamperedFileRejected() {
        val encrypted = BackupCrypto.encrypt("test".toByteArray(), password)
        assertTrue(runCatching { BackupCrypto.decrypt(encrypted, "wrong-test-passphrase".toCharArray()) }.isFailure)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertTrue(runCatching { BackupCrypto.decrypt(encrypted, password) }.isFailure)
    }

    @Test fun rejectsShortPasswordAndMalformedHeader() {
        assertTrue(runCatching { BackupCrypto.encrypt(byteArrayOf(1), "short".toCharArray()) }.isFailure)
        assertTrue(runCatching { BackupCrypto.decrypt(ByteArray(80), password) }.isFailure)
    }
}
