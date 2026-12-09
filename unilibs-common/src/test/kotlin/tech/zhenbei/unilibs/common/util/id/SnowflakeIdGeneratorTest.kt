package tech.zhenbei.unilibs.common.util.id

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant

class SnowflakeIdGeneratorTest {

    private val epoch = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `nextId produces positive monotonically increasing ids`() {
        val gen = SnowflakeIdGenerator(workerId = 1, epoch = epoch)
        val a = gen.nextId()
        val b = gen.nextId()
        val c = gen.nextId()
        assertTrue(a > 0)
        assertTrue(b > a)
        assertTrue(c > b)
    }

    @Test
    fun `rejects workerId out of range`() {
        assertThrows<IllegalArgumentException> {
            SnowflakeIdGenerator(workerId = 2000, epoch = epoch)
        }
    }

    @Test
    fun `accepts workerId boundary values`() {
        SnowflakeIdGenerator(workerId = 0, epoch = epoch)
        SnowflakeIdGenerator(workerId = 1023, epoch = epoch)
    }

    @Test
    fun `nextId is unique across many calls`() {
        val gen = SnowflakeIdGenerator(workerId = 1, epoch = epoch)
        val ids = (1..10000).map { gen.nextId() }
        assertEquals(10000, ids.toSet().size)
    }
}
