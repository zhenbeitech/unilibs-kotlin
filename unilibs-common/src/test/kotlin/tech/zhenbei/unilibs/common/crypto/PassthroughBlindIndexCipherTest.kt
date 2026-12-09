package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PassthroughBlindIndexCipherTest {

    private val cipher = PassthroughBlindIndexCipher()

    @Test
    fun `index is identity with null for blank`() {
        // 与 BlindIndexCipher 契约对齐：null/blank → null（不进索引）
        assertNull(cipher.index(null))
        assertNull(cipher.index(""))
        assertNull(cipher.index("   "))
        // 停用逃生：其余原样返回（idx 列落明文——重启用前须清空 idx 列，宿主运维手册口径）
        assertEquals("13800000000", cipher.index("13800000000"))
        assertTrue(cipher.index("13800000000")!!.length == 11)
    }
}
