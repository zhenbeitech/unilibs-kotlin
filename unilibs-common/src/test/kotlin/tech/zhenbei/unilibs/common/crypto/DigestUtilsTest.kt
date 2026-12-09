package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DigestUtilsTest {

    @Test
    fun `md5Hex matches known vector`() {
        // MD5("test") 标准向量
        assertEquals(
            "098f6bcd4621d373cade4e832627b4f6",
            DigestUtils.md5Hex("test")
        )
    }

    @Test
    fun `md5Hex returns 32 hex chars`() {
        val hex = DigestUtils.md5Hex("hello world")
        assertEquals(32, hex.length)
        assertTrue(hex.all { it in "0123456789abcdef" })
    }

    @Test
    fun `sha256Hex matches known vector`() {
        // SHA-256("abc") 标准向量
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            DigestUtils.sha256Hex("abc")
        )
    }

    @Test
    fun `sha256Hex returns 64 hex chars`() {
        val hex = DigestUtils.sha256Hex("hello world")
        assertEquals(64, hex.length)
        assertTrue(hex.all { it in "0123456789abcdef" })
    }

    @Test
    fun `hmacSha256Hex matches known vector`() {
        // RFC 4231 Test Case 2: key="Jefe", data="what do ya want for nothing?"
        assertEquals(
            "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843",
            DigestUtils.hmacSha256Hex("what do ya want for nothing?", "Jefe")
        )
    }

    @Test
    fun `generateRandomToken default 32 bytes yields 43 base64url chars`() {
        // 32 bytes -> 256 bits -> ceil(256/6)=43 base64 chars, no padding
        val token = DigestUtils.generateRandomToken()
        assertEquals(43, token.length)
        assertTrue(token.all { it.isLetterOrDigit() || it == '-' || it == '_' })
    }

    @Test
    fun `generateRandomToken produces unique values`() {
        val tokens = (1..100).map { DigestUtils.generateRandomToken() }
        assertEquals(100, tokens.toSet().size)
    }
}
