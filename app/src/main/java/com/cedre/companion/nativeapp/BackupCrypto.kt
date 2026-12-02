package com.cedre.companion.nativeapp

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned authenticated envelope. No password or key is persisted. */
internal object BackupCrypto {
    private val magic = "CEDREBACKUP1".toByteArray(Charsets.US_ASCII)
    const val MAX_PLAINTEXT = 8 * 1024 * 1024
    const val MAX_FILE = MAX_PLAINTEXT + 64
    private const val SALT_SIZE = 16
    private const val NONCE_SIZE = 12
    private const val ITERATIONS = 600_000

    fun encrypt(payload: ByteArray, password: CharArray): ByteArray {
        require(payload.size <= MAX_PLAINTEXT)
        val random = SecureRandom()
        val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
        val nonce = ByteArray(NONCE_SIZE).also(random::nextBytes)
        val header = magic + salt + nonce
        return header + cipher(Cipher.ENCRYPT_MODE, password, salt, nonce, header).doFinal(payload)
    }

    fun decrypt(file: ByteArray, password: CharArray): ByteArray {
        val headerSize = magic.size + SALT_SIZE + NONCE_SIZE
        require(file.size in (headerSize + 16)..MAX_FILE)
        require(file.copyOfRange(0, magic.size).contentEquals(magic))
        val salt = file.copyOfRange(magic.size, magic.size + SALT_SIZE)
        val nonce = file.copyOfRange(magic.size + SALT_SIZE, headerSize)
        return cipher(Cipher.DECRYPT_MODE, password, salt, nonce, file.copyOfRange(0, headerSize))
            .doFinal(file, headerSize, file.size - headerSize).also { require(it.size <= MAX_PLAINTEXT) }
    }

    private fun cipher(mode: Int, password: CharArray, salt: ByteArray, nonce: ByteArray, header: ByteArray): Cipher {
        require(password.size in 12..128)
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val key = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
                updateAAD(header)
            }
        } finally { key.fill(0) }
    }
}
