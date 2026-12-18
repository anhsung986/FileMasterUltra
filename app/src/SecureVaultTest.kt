package com.filemaster.ultra.core

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class SecureVaultTest {
    @Test fun encryptDecryptRoundTrip() {
        val input = "FileMaster Ultra kiểm tra mã hóa".toByteArray()
        val encrypted = SecureVault.encrypt(input, "correct horse battery staple".toCharArray())
        assertArrayEquals(input, SecureVault.decrypt(encrypted, "correct horse battery staple".toCharArray()))
    }
}
