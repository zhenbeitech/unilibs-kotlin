package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.nio.charset.StandardCharsets

class HmacSha256BlindIndexCipherTest {

    private val key32 = "0123456789abcdef0123456789abcdef".toByteArray(StandardCharsets.US_ASCII)
    private val otherKey32 = "abcdef0123456789abcdef0123456789".toByteArray(StandardCharsets.US_ASCII)

    @Test
    fun `index is deterministic for same plaintext and key`() {
        val cipher = HmacSha256BlindIndexCipher(key32)

        assertEquals(cipher.index("13800000000"), cipher.index("13800000000"))
        assertEquals(cipher.index("13800000000"), HmacSha256BlindIndexCipher(key32.clone()).index("13800000000"))
    }

    @Test
    fun `index is fixed width lowercase hex`() {
        val cipher = HmacSha256BlindIndexCipher(key32)

        val idx = cipher.index("13800000000")!!

        assertEquals(64, idx.length)
        assertTrue(idx.matches(Regex("[0-9a-f]{64}")))
        // DDL 列宽依据：不同输入同样 64 字符
        val other = cipher.index("_different-input-🔑")!!
        assertEquals(64, other.length)
        assertTrue(other.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun `null and blank produce null index`() {
        val cipher = HmacSha256BlindIndexCipher(key32)

        assertNull(cipher.index(null))
        assertNull(cipher.index(""))
        assertNull(cipher.index("   "))
    }

    @Test
    fun `different plaintexts produce different indexes`() {
        val cipher = HmacSha256BlindIndexCipher(key32)

        assertNotEquals(cipher.index("13800000000"), cipher.index("13800000001"))
    }

    @Test
    fun `pepper is independent of other peppers`() {
        // key 独立性：不同 pepper 对同明文产出不同 idx；盲索引不依赖 CredentialCipherHolder/加密主密钥装配
        val cipher = HmacSha256BlindIndexCipher(key32)
        val otherCipher = HmacSha256BlindIndexCipher(otherKey32)

        assertNotEquals(cipher.index("13800000000"), otherCipher.index("13800000000"))
        assertEquals(cipher.index("13800000000"), cipher.index("13800000000"))
    }

    @Test
    fun `missing key fails fast on first use with guidance`() {
        // 构造不校验（无凭据启动面不炸）；首次实际用钥 fail-fast
        val missing = HmacSha256BlindIndexCipher(null)
        val blank = HmacSha256BlindIndexCipher("   ".toByteArray(StandardCharsets.US_ASCII))
        val wrongLength = HmacSha256BlindIndexCipher("short-key".toByteArray(StandardCharsets.US_ASCII))

        for (cipher in listOf(missing, blank, wrongLength)) {
            val ex = assertThrows<IllegalStateException> { cipher.index("13800000000") }
            assertEquals(HmacSha256BlindIndexCipher.DEFAULT_BLIND_INDEX_KEY_INVALID_MESSAGE, ex.message)
            assertTrue(ex.message!!.contains("openssl rand -base64 32"))
        }
        // 构造与未触达状态可安静存在
        assertNotNull(HmacSha256BlindIndexCipher(null))
    }

    @Test
    fun `host supplied key invalid message overrides the default`() {
        // 宿主注入机制契约：环境变量名等配置指引属宿主（示例 EXAMPLE_CRYPTO_BLIND_INDEX_KEY）
        val hint =
            "盲索引密钥未配置或非法。请设置环境变量 EXAMPLE_CRYPTO_BLIND_INDEX_KEY 为 Base64 编码的 32 字节 HMAC 密钥"
        val cipher = HmacSha256BlindIndexCipher(null, hint)

        val ex = assertThrows<IllegalStateException> { cipher.index("13800000000") }
        assertEquals(hint, ex.message)
    }

    @Test
    fun `defensive key copy cannot be mutated after construction`() {
        val key = key32.clone()
        val cipher = HmacSha256BlindIndexCipher(key)
        val before = cipher.index("13800000000")

        key[0] = (key[0].toInt() xor 0x55).toByte()

        assertEquals(before, cipher.index("13800000000"))
    }
}
