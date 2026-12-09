package tech.zhenbei.unilibs.common.crypto

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CredentialCipherHolderTest {

    @BeforeEach
    fun resetBefore() {
        CredentialCipherHolder.clear()
    }

    @AfterEach
    fun resetAfter() {
        CredentialCipherHolder.clear()
    }

    @Test
    fun `require throws when not assembled`() {
        // TypeHandler 被反射构造但宿主装配缺失的理论分支
        val ex = assertThrows<IllegalStateException> { CredentialCipherHolder.require() }
        assertEquals("加密层未装配", ex.message)
    }

    @Test
    fun `set then require returns same instance`() {
        val cipher = PassthroughCredentialCipher()

        CredentialCipherHolder.set(cipher)

        assertSame(cipher, CredentialCipherHolder.require())
    }
}
