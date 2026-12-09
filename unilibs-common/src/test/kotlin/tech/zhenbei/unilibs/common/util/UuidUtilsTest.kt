package tech.zhenbei.unilibs.common.util

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.common.util.id.UuidUtils

class UuidUtilsTest {

    @Test
    fun `randomUUID returns canonical 36-char format`() {
        val uuid = UuidUtils.randomUUID()
        assertEquals(36, uuid.length)
        assertTrue(uuid.matches(Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")))
    }

    @Test
    fun `simpleUUID has no dashes`() {
        val uuid = UuidUtils.simpleUUID()
        assertEquals(32, uuid.length)
        assertFalse(uuid.contains("-"))
    }

    @OptIn(kotlin.uuid.ExperimentalUuidApi::class)
    @Test
    fun `generateV7 returns canonical uuid and version 7`() {
        val uuid = UuidUtils.generateV7()
        assertEquals(36, uuid.length)
        // version nibble (char at index 14) should be '7'
        assertEquals('7', uuid[14])
    }

    @OptIn(kotlin.uuid.ExperimentalUuidApi::class)
    @Test
    fun `generateV7 produces unique values`() {
        val uuids = (1..1000).map { UuidUtils.generateV7() }
        assertEquals(1000, uuids.toSet().size)
    }
}
