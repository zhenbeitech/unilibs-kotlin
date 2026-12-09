package tech.zhenbei.unilibs.jooq.rsql

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * RsqlFilters 解析骨架测试（对齐标准行为集）。
 */
class RsqlFiltersTest {

    private data class Comparison(val selector: String, val operator: String, val arguments: List<String>)

    private fun parseAll(filter: String?): List<Comparison> {
        val out = mutableListOf<Comparison>()
        RsqlFilters.parse(filter) { s, op, args -> out.add(Comparison(s, op, args)) }
        return out
    }

    @Test
    fun `null and blank filter produce no comparisons`() {
        assertEquals(emptyList<Comparison>(), parseAll(null))
        assertEquals(emptyList<Comparison>(), parseAll(""))
        assertEquals(emptyList<Comparison>(), parseAll("   "))
    }

    @Test
    fun `and-only filters flatten in order`() {
        val result = parseAll("status==ACTIVE;owner_staff_id=in=(11,12)")
        assertEquals(
            listOf(
                Comparison("status", "==", listOf("ACTIVE")),
                Comparison("owner_staff_id", "=in=", listOf("11", "12"))
            ),
            result
        )
    }

    @Test
    fun `parenthesized and-groups flatten recursively`() {
        val result = parseAll("(status==1;member_type==external);created_at=ge=2026-01-01T00:00:00")
        assertEquals(3, result.size)
        assertEquals("created_at", result[2].selector)
    }

    @Test
    fun `syntax errors are reported as invalid`() {
        for (bad in listOf("type==", "foo", "a==1;")) {
            val ex = assertThrows<IllegalArgumentException> { parseAll(bad) }
            assertEquals("Invalid RSQL filter syntax", ex.message)
        }
    }

    @Test
    fun `cross-field or is rejected`() {
        val ex = assertThrows<IllegalArgumentException> { parseAll("a==1,b==2") }
        assertEquals("Cross-field OR is not supported; use =in= for multi-value fields", ex.message)
    }

    @Test
    fun `too many nodes is rejected`() {
        val filter = (1..120).joinToString(";") { "status==$it" }
        val ex = assertThrows<IllegalArgumentException> { parseAll(filter) }
        assertEquals("filter is too complex", ex.message)
    }

    @Test
    fun `too long filter is rejected`() {
        val filter = "status==" + "a".repeat(5000)
        val ex = assertThrows<IllegalArgumentException> { parseAll(filter) }
        assertEquals("filter is too complex", ex.message)
    }

    @Test
    fun `containsValue accepts only full wrapping wildcard`() {
        assertEquals("张", RsqlFilters.containsValue("*张*", "name"))
        assertEquals("a b", RsqlFilters.containsValue("*a b*", "name"))
    }

    @Test
    fun `containsValue rejects partial or embedded wildcards`() {
        for (raw in listOf("张*", "*张", "a*b", "*", "**", "*a*b*")) {
            val ex = assertThrows<IllegalArgumentException> { RsqlFilters.containsValue(raw, "name") }
            assertEquals("RSQL wildcard is restricted to contains syntax: name==*value*", ex.message)
        }
    }

    @Test
    fun `bare value passes through containsValue unchanged`() {
        assertEquals("abc", RsqlFilters.containsValue("abc", "name"))
    }

    @Test
    fun `merge appends non-blank fragments with semicolon`() {
        assertEquals("a==1;b==2", RsqlFilters.merge("a==1", listOf("b==2", null, "")))
        assertEquals("b==2", RsqlFilters.merge(null, listOf("b==2")))
        assertNull(RsqlFilters.merge(null, listOf(null, "")))
        assertNull(RsqlFilters.merge("  ", listOf(" ")))
    }
}
