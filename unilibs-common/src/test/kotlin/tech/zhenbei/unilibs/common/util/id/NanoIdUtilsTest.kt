package tech.zhenbei.unilibs.common.util.id

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class NanoIdUtilsTest {

    @Test
    fun `generate default returns 21-char string`() {
        val id = NanoIdUtils.generate()
        assertEquals(21, id.length)
    }

    @Test
    fun `generate with size returns requested length`() {
        val id = NanoIdUtils.generate(10)
        assertEquals(10, id.length)
    }

    @Test
    fun `generate produces unique values`() {
        val ids = (1..1000).map { NanoIdUtils.generate() }
        assertEquals(1000, ids.toSet().size)
    }

    @Test
    fun `custom uses only provided alphabet`() {
        val alphabet = "01"
        val id = NanoIdUtils.custom(alphabet, 50)
        assertEquals(50, id.length)
        assertTrue(id.all { it in alphabet })
    }

    @Test
    fun `standardId is 21 chars lowercase alphanumeric`() {
        val id = NanoIdUtils.standardId()
        val expected = "0123456789abcdefghijklmnopqrstuvwxyz"
        assertEquals(21, id.length)
        assertTrue(id.all { it in expected })
    }

    @Test
    fun `shortId is 12 chars lowercase alphanumeric`() {
        val id = NanoIdUtils.shortId()
        val expected = "0123456789abcdefghijklmnopqrstuvwxyz"
        assertEquals(12, id.length)
        assertTrue(id.all { it in expected })
    }

    @Test
    fun `secret is 32 chars mixed-case alphanumeric`() {
        val id = NanoIdUtils.secret()
        val expected = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
        assertEquals(32, id.length)
        assertTrue(id.all { it in expected })
    }

    @Test
    fun `custom rejects empty alphabet`() {
        assertThrows<IllegalArgumentException> { NanoIdUtils.custom("", 10) }
    }
}
