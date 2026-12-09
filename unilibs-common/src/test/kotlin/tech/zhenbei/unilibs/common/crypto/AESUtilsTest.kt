package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import javax.crypto.spec.SecretKeySpec

class AESUtilsTest {

    private val keyBytes = "0123456789abcdef0123456789abcdef".toByteArray(Charsets.US_ASCII)
    private val key = SecretKeySpec(keyBytes, "AES")

    @Test
    fun `gcm round trip via secret key`() {
        val encrypted = AESUtils.encrypt("含中文内容🔐", key)
        assertEquals("含中文内容🔐", AESUtils.decrypt(encrypted, key))
    }

    @Test
    fun `gcm round trip via string key`() {
        // String 密钥路径无 KDF：调用方必须给原始 16/24/32 字节串（存量怪癖，KDoc 已注明）
        val encrypted = AESUtils.encrypt("plain-text", "my-string-key-16")
        assertEquals("plain-text", AESUtils.decrypt(encrypted, "my-string-key-16"))
    }

    @Test
    fun `cbc round trip with embedded iv`() {
        val encrypted = AESUtils.encrypt("cbc-content", key, AESUtils.AESMode.CBC)
        assertEquals("cbc-content", AESUtils.decrypt(encrypted, key, AESUtils.AESMode.CBC))
    }

    @Test
    fun `same plaintext yields different ciphertext under gcm`() {
        assertNotEquals(
            AESUtils.encrypt("same", key),
            AESUtils.encrypt("same", key)
        )
    }

    @Test
    fun `tampered ciphertext decrypts to null instead of throwing`() {
        val encrypted = AESUtils.encrypt("tamper-target", key)
        val tampered = encrypted.substring(0, encrypted.length - 2) + (if (encrypted.endsWith("AA")) "BB" else "AA")

        assertNull(AESUtils.decrypt(tampered, key))
    }

    @Test
    fun `null and blank input decrypts to null`() {
        assertNull(AESUtils.decrypt(null, key))
        assertNull(AESUtils.decrypt("", key))
        assertNull(AESUtils.decrypt("  ", key))
    }

    @Test
    fun `key string round trip and quick encrypt`() {
        val (encrypted, keyString) = AESUtils.quickEncrypt("quick")

        assertEquals("quick", AESUtils.quickDecrypt(encrypted, keyString))

        assertArrayEquals(keyBytes, AESUtils.stringToKey(AESUtils.keyToString(key)).encoded)
    }

    @Test
    fun `large data round trip`() {
        val data = ByteArray(4096) { (it % 251).toByte() }

        val encrypted = AESUtils.encryptLargeData(data, key)
        assertArrayEquals(data, AESUtils.decryptLargeData(encrypted, key))
    }

    @Test
    fun `generateKey supports standard sizes`() {
        for (size in listOf(128, 192, 256)) {
            assertEquals(size / 8, AESUtils.generateKey(size).encoded.size)
        }
        assertThrows(IllegalArgumentException::class.java) { AESUtils.generateKey(100) }
    }
}
