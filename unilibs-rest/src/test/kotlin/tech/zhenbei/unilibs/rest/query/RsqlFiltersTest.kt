package tech.zhenbei.unilibs.rest.query

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * RsqlFilters 骨架护栏文案与时间字段 helper 的行为锁（REST_API_STANDARD.md §四.2/§五.4）：
 * 超护栏（长度/节点/深度）文案逐字对齐标准「filter is too complex」；
 * requireRangeOperator 放行比较算子六件套，requireInstant 收 ISO-8601 字面量。
 */
class RsqlFiltersTest {

    @Test
    fun lengthGuardUsesStandardVerbatimMessage() {
        val tooLong = "name==" + "x".repeat(4091) // 4097 chars
        val e = assertThrows(IllegalArgumentException::class.java) {
            RsqlFilters.parse(tooLong) { _, _, _ -> }
        }
        assertEquals("filter is too complex", e.message)
    }

    @Test
    fun nodesAndDepthGuardsUseStandardVerbatimMessage() {
        val tooManyNodes = List(101) { "name==a" }.joinToString(";")
        assertEquals(
            "filter is too complex",
            assertThrows(IllegalArgumentException::class.java) {
                RsqlFilters.parse(tooManyNodes) { _, _, _ -> }
            }.message
        )

        // rsql-parser 会折叠「单叶子冗余括号」，深度护栏须用真嵌套组触发：10 层 > 8
        var chain = "name==a"
        repeat(10) {
            chain = "($chain;name==b)"
        }
        val tooDeep = chain
        assertEquals(
            "filter is too complex",
            assertThrows(IllegalArgumentException::class.java) {
                RsqlFilters.parse(tooDeep) { _, _, _ -> }
            }.message
        )
    }

    @Test
    fun requireRangeOperatorAcceptsComparisonOpsOnly() {
        for (op in arrayOf("==", "!=", "=gt=", "=ge=", "=lt=", "=le=")) {
            assertDoesNotThrow { RsqlFilters.requireRangeOperator(op, "created_at") }
        }
        val e = assertThrows(IllegalArgumentException::class.java) {
            RsqlFilters.requireRangeOperator("=in=", "created_at")
        }
        assertTrue(e.message!!.contains("created_at"))
    }

    @Test
    fun requireRangeOperatorAllowedSetVariantReportsActualWhitelist() {
        // 允许集变体：报文逐字列出调用方传入的放行集（两界区间模型不含 != 时传五件套）
        val e = assertThrows(IllegalArgumentException::class.java) {
            RsqlFilters.requireRangeOperator("!=", "created_at", listOf("==", "=gt=", "=ge=", "=lt=", "=le="))
        }
        assertEquals("created_at supports == =gt= =ge= =lt= =le= only, got: !=", e.message)
    }

    @Test
    fun requireInstantParsesIso8601AndRejectsGarbage() {
        assertEquals(
            Instant.parse("2026-08-01T00:00:00Z"),
            RsqlFilters.requireInstant("2026-08-01T00:00:00Z", "created_at")
        )
        assertThrows(IllegalArgumentException::class.java) {
            RsqlFilters.requireInstant("not-a-time", "created_at")
        }
    }

    /**
     * naive 字面量按服务器本地时区解析（§五.4；2026-10-28 R5 对齐修正：原按
     * UTC——body 与 filter 对同一字面量取值差一个时区偏移）。
     */
    @Test
    fun requireInstantParsesNaiveLiteralInServerLocalZone() {
        val expected = LocalDateTime.parse("2026-08-01T00:00:00")
            .atZone(ZoneId.systemDefault()).toInstant()
        // 纯日期 = 当日零点；无时区日期时间同口径
        assertEquals(expected, RsqlFilters.requireInstant("2026-08-01", "created_at"))
        assertEquals(expected, RsqlFilters.requireInstant("2026-08-01T00:00:00", "created_at"))
    }
}
