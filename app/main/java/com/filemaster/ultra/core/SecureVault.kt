package com.filemaster.ultra.core

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** AES-256-GCM file payload format: magic(4) + salt(16) + nonce(12) + ciphertext/tag. */
object SecureVault {
    private const val MAGIC = "FMU1"
    fun encrypt(data: ByteArray, password: CharArray): ByteArray {
        val random = SecureRandom(); val salt = ByteArray(16).also(random::nextBytes); val nonce = ByteArray(12).also(random::nextBytes)
        val spec = PBEKeySpec(password, salt, 210_000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, nonce))
        return MAGIC.toByteArray() + salt + nonce + cipher.doFinal(data)
    }
    fun decrypt(payload: ByteArray, password: CharArray): ByteArray {
        require(payload.size > 32 && payload.copyOfRange(0, 4).decodeToString() == MAGIC) { "Không phải tệp FileMaster đã mã hóa" }
        val salt = payload.copyOfRange(4, 20); val nonce = payload.copyOfRange(20, 32)
        val spec = PBEKeySpec(password, salt, 210_000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, nonce))
        return cipher.doFinal(payload.copyOfRange(32, payload.size))
    }
}
