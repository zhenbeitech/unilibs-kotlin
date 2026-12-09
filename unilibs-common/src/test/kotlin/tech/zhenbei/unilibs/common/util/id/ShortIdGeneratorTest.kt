package tech.zhenbei.unilibs.common.util.id

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant

class ShortIdGeneratorTest {

    private val epoch = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `nextId produces 12-char lowercase base36 ids`() {
        val gen = ShortIdGenerator(workerId = 1, epoch = epoch)
        repeat(1000) {
            val id = gen.nextId()
            assertEquals(ShortIdGenerator.ID_LENGTH, id.length)
            assertTrue(id.all { it in '0'..'9' || it in 'a'..'z' }, "id must be lowercase base36: $id")
        }
    }

    @Test
    fun `nextId is strictly increasing and unique per worker`() {
        val gen = ShortIdGenerator(workerId = 1, epoch = epoch)
        val ids = (1..10000).map { gen.nextId() }
        // base36 定长字典序 == 数值序，近似时间递增
        ids.zipWithNext().forEach { (prev, cur) ->
            assertTrue(prev < cur, "ids must be strictly increasing: $prev < $cur failed")
        }
        assertEquals(10000, ids.toSet().size)
    }

    @Test
    fun `rejects workerId out of range`() {
        assertThrows<IllegalArgumentException> {
            ShortIdGenerator(workerId = 2000, epoch = epoch)
        }
    }

    @Test
    fun `accepts workerId boundary values`() {
        ShortIdGenerator(workerId = 0, epoch = epoch)
        ShortIdGenerator(workerId = 1023, epoch = epoch)
    }

    @Test
    fun `decode inverts nextId`() {
        val gen = ShortIdGenerator(workerId = 42, epoch = epoch)
        val id = gen.nextId()
        val decoded = ShortIdGenerator.decode(id, epoch)

        assertEquals(42L, decoded.workerId)
        assertTrue(decoded.sequence in 0..2047, "sequence out of range: ${decoded.sequence}")
        // 解析出的时间戳应贴近生成时刻（允许 2 秒抖动）
        val now = System.currentTimeMillis()
        assertTrue(Math.abs(decoded.timestamp.toEpochMilli() - now) < 2000L)
    }

    @Test
    fun `different workerIds produce distinct ids in same millisecond`() {
        val genA = ShortIdGenerator(workerId = 0, epoch = epoch)
        val genB = ShortIdGenerator(workerId = 1023, epoch = epoch)
        assertNotEquals(genA.nextId(), genB.nextId())
    }
}
