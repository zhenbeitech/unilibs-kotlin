package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PasswordUtilsTest {

    @Test
    fun `bcrypt round trip with checkPassword`() {
        val digest = PasswordUtils.genHashPassword("S3cret!口令")

        assertTrue(digest.startsWith("\$2"))
        assertTrue(PasswordUtils.checkPassword("S3cret!口令", digest))
        assertFalse(PasswordUtils.checkPassword("wrong-password", digest))
    }

    @Test
    fun `explicit cost is honored in generated hash`() {
        val digest = PasswordUtils.genHashPassword("pw", 12)

        assertTrue(PasswordUtils.needsRehash(digest, 12).not())
        assertTrue(PasswordUtils.needsRehash(digest, 13))
    }

    @Test
    fun `needsRehash defaults to standard cost`() {
        val digest = PasswordUtils.genHashPassword("pw")

        // 默认 cost=10 生成：minCost=10 不需要重哈希
        assertFalse(PasswordUtils.needsRehash(digest))
    }

    @Test
    fun `needsRehash treats unparsable digest as needing rehash`() {
        assertTrue(PasswordUtils.needsRehash("not-a-bcrypt"))
        assertTrue(PasswordUtils.needsRehash(""))
    }

    @Test
    fun `cost out of range is rejected`() {
        assertThrows<IllegalArgumentException> { PasswordUtils.genHashPassword("pw", 3) }
        assertThrows<IllegalArgumentException> { PasswordUtils.genHashPassword("pw", 32) }
    }

    @Test
    fun `validatePassword grades strength and gives suggestions`() {
        val weak = PasswordUtils.validatePassword("abc")
        assertFalse(weak.isValid)
        assertEquals(PasswordUtils.PasswordStrength.WEAK, weak.strength)
        assertTrue(weak.suggestions.isNotEmpty())

        val strong = PasswordUtils.validatePassword("Str0ng!Passw0rd")
        assertTrue(strong.isValid)
        assertEquals(PasswordUtils.PasswordStrength.STRONG, strong.strength)
        assertTrue(strong.suggestions.isEmpty())
    }

    @Test
    fun `generateRandomPassword meets length and character classes`() {
        val pw = PasswordUtils.generateRandomPassword(16)

        assertEquals(16, pw.length)
        assertTrue(pw.any { it.isLowerCase() })
        assertTrue(pw.any { it.isUpperCase() })
        assertTrue(pw.any { it.isDigit() })
        assertTrue(pw.any { !it.isLetterOrDigit() })
        // 二次校验也必须过自家强度验证
        assertTrue(PasswordUtils.validatePasswordStrength(pw) != PasswordUtils.PasswordStrength.WEAK)
    }
}
