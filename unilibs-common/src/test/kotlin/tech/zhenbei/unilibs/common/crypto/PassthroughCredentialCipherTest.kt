package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PassthroughCredentialCipherTest {

    private val cipher = PassthroughCredentialCipher()

    @Test
    fun `encrypt is identity without version prefix`() {
        assertNull(cipher.encrypt(null))
        assertEquals("", cipher.encrypt(""))
        assertEquals("plain-secret", cipher.encrypt("plain-secret"))
        assertFalse(cipher.encrypt("plain-secret")!!.startsWith("v1:"))
    }

    @Test
    fun `decrypt is identity even for versioned shapes`() {
        assertNull(cipher.decrypt(null))
        assertEquals("", cipher.decrypt(""))
        assertEquals("plain-secret", cipher.decrypt("plain-secret"))
        // v1: 形态输入原样返回（停用期间存量密文不可解，由宿主装配侧 WARN 提示）
        assertEquals("v1:QUJDREVGR0hJSktMTU5PUA", cipher.decrypt("v1:QUJDREVGR0hJSktMTU5PUA"))
    }
}
