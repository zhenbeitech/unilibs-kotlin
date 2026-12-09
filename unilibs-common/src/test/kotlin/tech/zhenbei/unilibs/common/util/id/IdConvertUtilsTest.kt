package tech.zhenbei.unilibs.common.util.id

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class IdConvertUtilsTest {

    @Test
    fun `toLong parses valid numeric`() {
        assertEquals(123L, IdConvertUtils.toLong("123"))
    }

    @Test
    fun `toLong returns null for blank`() {
        assertNull(IdConvertUtils.toLong(null))
        assertNull(IdConvertUtils.toLong(""))
        assertNull(IdConvertUtils.toLong("   "))
    }

    @Test
    fun `toLong throws on invalid format`() {
        assertThrows<IllegalArgumentException> { IdConvertUtils.toLong("abc") }
    }

    @Test
    fun `toLongOrDefault uses default when null or invalid`() {
        assertEquals(42L, IdConvertUtils.toLongOrDefault(null, 42L))
        assertEquals(42L, IdConvertUtils.toLongOrDefault("abc", 42L))
        assertEquals(7L, IdConvertUtils.toLongOrDefault("7", 42L))
    }

    @Test
    fun `toString of Long returns string or null`() {
        assertEquals("99", IdConvertUtils.toString(99L))
        assertNull(IdConvertUtils.toString(null))
    }

    @Test
    fun `toStringList maps longs`() {
        assertEquals(listOf("1", "2", "3"), IdConvertUtils.toStringList(listOf(1L, 2L, 3L)))
        assertNull(IdConvertUtils.toStringList(null))
    }

    @Test
    fun `toLongList maps valid strings`() {
        assertEquals(listOf(1L, 2L, 3L), IdConvertUtils.toLongList(listOf("1", "2", "3")))
        assertNull(IdConvertUtils.toLongList(null))
    }

    @Test
    fun `toLongList throws IllegalArgumentException on blank element`() {
        assertThrows<IllegalArgumentException> {
            IdConvertUtils.toLongList(listOf("1", "  ", "3"))
        }
    }

    @Test
    fun `isValidNumericId checks format`() {
        assertTrue(IdConvertUtils.isValidNumericId("123"))
        assertFalse(IdConvertUtils.isValidNumericId(null))
        assertFalse(IdConvertUtils.isValidNumericId(""))
        assertFalse(IdConvertUtils.isValidNumericId("12a"))
    }

    @Test
    fun `extension toLongId works on String nullable`() {
        assertEquals(5L, "5".toLongId())
        val nullable: String? = null
        assertNull(nullable.toLongId())
    }

    @Test
    fun `extension toStringId works on Long nullable`() {
        assertEquals("5", 5L.toStringId())
        assertNull(null.toStringId())
    }
}
