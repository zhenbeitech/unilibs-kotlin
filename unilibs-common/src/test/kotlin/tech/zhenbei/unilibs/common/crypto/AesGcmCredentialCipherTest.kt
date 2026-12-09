package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import java.nio.charset.StandardCharsets
import java.security.Provider
import java.security.Security
import java.util.concurrent.atomic.AtomicInteger

class AesGcmCredentialCipherTest {

    private val key32 = "0123456789abcdef0123456789abcdef".toByteArray(StandardCharsets.US_ASCII)

    @Test
    fun `roundTrip restores plaintext`() {
        val cipher = AesGcmCredentialCipher(key32)
        for (plaintext in listOf("s3cr3t!", "含中文的凭据🔑", "x".repeat(4096), "  padded  ")) {
            assertEquals(plaintext, cipher.decrypt(cipher.encrypt(plaintext)))
        }
    }

    @Test
    fun `encrypt is randomized and version prefixed`() {
        val cipher = AesGcmCredentialCipher(key32)
        val first = cipher.encrypt("same-plaintext")!!
        val second = cipher.encrypt("same-plaintext")!!

        assertTrue(first.startsWith("v1:"))
        assertTrue(second.startsWith("v1:"))
        assertNotEquals(first, second)
        assertEquals("same-plaintext", cipher.decrypt(first))
        assertEquals("same-plaintext", cipher.decrypt(second))
    }

    @Test
    fun `null and empty pass through on both directions`() {
        val cipher = AesGcmCredentialCipher(key32)

        assertNull(cipher.encrypt(null))
        assertEquals("", cipher.encrypt(""))
        assertNull(cipher.decrypt(null))
        assertEquals("", cipher.decrypt(""))
    }

    @Test
    fun `legacy plaintext returns as is`() {
        val cipher = AesGcmCredentialCipher(key32)

        // 无 vN: 前缀 = 存量明文，懒迁移读侧兼容
        assertEquals("plain-legacy-secret", cipher.decrypt("plain-legacy-secret"))
        assertEquals("v1Xnot-a-prefix", cipher.decrypt("v1Xnot-a-prefix"))
        // 大写 V、版本位后非冒号：均不构成版本前缀
        assertEquals("V1:QUJDREVGR0hJSktMTU5PUA", cipher.decrypt("V1:QUJDREVGR0hJSktMTU5PUA"))
        assertEquals("v12:QUJDREVGR0hJSktMTU5PUA", cipher.decrypt("v12:QUJDREVGR0hJSktMTU5PUA"))
    }

    @Test
    fun `unknown version prefix is rejected`() {
        val cipher = AesGcmCredentialCipher(key32)

        val ex2 = assertThrows<IllegalStateException> { cipher.decrypt("v2:QUJDREVGR0hJSktMTU5PUA") }
        assertTrue(ex2.message!!.contains("v2"))
        assertTrue(ex2.message!!.contains("升级"))
        assertThrows<IllegalStateException> { cipher.decrypt("v9:QUJDREVGR0hJSktMTU5PUA") }
    }

    @Test
    fun `tampered ciphertext is rejected without echoing ciphertext`() {
        val cipher = AesGcmCredentialCipher(key32)
        val stored = cipher.encrypt("tamper-target")!!
        val tampered = tamperBase64Body(stored)

        assertNotEquals(stored, tampered)
        val ex = assertThrows<IllegalStateException> { cipher.decrypt(tampered) }
        assertFalse(ex.message!!.contains(stored))
        assertFalse(ex.message!!.contains(tampered))
    }

    @Test
    fun `corrupt versioned payload is rejected without echoing ciphertext`() {
        val cipher = AesGcmCredentialCipher(key32)

        val ex1 = assertThrows<IllegalStateException> { cipher.decrypt("v1:!!!!!not-base64!!!!!") }
        assertFalse(ex1.message!!.contains("v1:!!!!!not-base64!!!!!"))
        // 短于 IV+tag 的载荷
        val ex2 = assertThrows<IllegalStateException> { cipher.decrypt("v1:QUJD") }
        assertFalse(ex2.message!!.contains("QUJD"))
    }

    @Test
    fun `missing key fails fast on first use with config guidance`() {
        val cipher = AesGcmCredentialCipher(null as ByteArray?)

        val ex1 = assertThrows<IllegalStateException> { cipher.encrypt("secret") }
        assertEquals(AesGcmCredentialCipher.DEFAULT_MASTER_KEY_INVALID_MESSAGE, ex1.message)
        assertTrue(ex1.message!!.contains("openssl rand -base64 32"))
        val ex2 = assertThrows<IllegalStateException> { cipher.decrypt("v1:QUJDREVGR0hJSktMTU5PUA") }
        assertTrue(ex2.message!!.contains("openssl rand -base64 32"))
    }

    @Test
    fun `host supplied key invalid message overrides the default`() {
        // 宿主注入机制契约：环境变量名等配置指引属宿主（示例 EXAMPLE_CRYPTO_MASTER_KEY），随构造参数注入
        val hint = "凭据加密主密钥未配置或非法。请设置环境变量 EXAMPLE_CRYPTO_MASTER_KEY 为 Base64 编码的 32 字节 " +
                "AES-256 密钥（生成：openssl rand -base64 32），配置后重启进程。"
        val cipher = AesGcmCredentialCipher(null, hint)

        val ex = assertThrows<IllegalStateException> { cipher.encrypt("secret") }
        assertEquals(hint, ex.message)
    }

    @Test
    fun `wrong key length fails fast on first use`() {
        for (bad in listOf(byteArrayOf(), ByteArray(16), ByteArray(31), ByteArray(33))) {
            val cipher = AesGcmCredentialCipher(bad)
            val ex = assertThrows<IllegalStateException> { cipher.encrypt("secret") }
            assertEquals(AesGcmCredentialCipher.DEFAULT_MASTER_KEY_INVALID_MESSAGE, ex.message)
        }
    }

    @Test
    fun `constructor does not validate key`() {
        assertDoesNotThrow { AesGcmCredentialCipher(null as ByteArray?) }
        assertDoesNotThrow { AesGcmCredentialCipher(ByteArray(3)) }
    }

    @Test
    fun `master key is defensively copied`() {
        val key = key32.clone()
        val cipher = AesGcmCredentialCipher(key)
        val stored = cipher.encrypt("aliased")!!

        key.fill(0)

        assertEquals("aliased", cipher.decrypt(stored))
    }

    @Test
    fun `custom provider is handed to cipher getInstance`() {
        val consulted = AtomicInteger()
        val sunJce = Security.getProvider("SunJCE")
        assertNotNull(sunJce, "SunJCE 应在测试 JVM 内可用")

        // 测试桩 Provider：Cipher 服务查询转发 SunJCE（保证可用）并记录命中，正向证明 getInstance 收到该 Provider
        val stub: Provider = object : Provider("UnilibsStubJce", 1.0, "test stub delegating to SunJCE") {
            override fun getService(type: String?, algorithm: String?): Service? {
                if (type == "Cipher") {
                    consulted.incrementAndGet()
                }
                return sunJce.getService(type, algorithm)
            }
        }

        val cipher = AesGcmCredentialCipher(key32, jceProvider = stub)
        val stored = cipher.encrypt("provider-injected")!!

        assertTrue(stored.startsWith("v1:"))
        assertEquals("provider-injected", cipher.decrypt(stored))
        assertTrue(consulted.get() > 0)
    }

    /** 替换 Base64 体内一个字符（保持合法 Base64 编码），打中 GCM 认证失败路径。 */
    private fun tamperBase64Body(stored: String): String {
        val body = stored.substring(AesGcmCredentialCipher.VERSION_PREFIX.length)
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-"
        val original = body[8]
        val replacement = alphabet.first { it != original }
        return AesGcmCredentialCipher.VERSION_PREFIX + body.substring(0, 8) + replacement + body.substring(9)
    }
}
