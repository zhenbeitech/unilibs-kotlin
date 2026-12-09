package tech.zhenbei.unilibs.jooq.rsql

import org.jooq.Field
import org.jooq.SQLDialect
import org.jooq.impl.DSL
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import tech.zhenbei.unilibs.jooq.extension.PageRequests

/**
 * 排序解析（`sort=created_at,-name` 语法）与分页钳制测试（对齐 Pages 标准语义）。
 */
class RsqlSortsTest {

    private val createdAt: Field<*> = DSL.field(DSL.name("created_at"))
    private val username: Field<*> = DSL.field(DSL.name("username"))
    private val whitelist = mapOf("created_at" to createdAt, "username" to username)

    private fun render(sort: org.jooq.SortField<*>) =
        DSL.using(SQLDialect.POSTGRES).render(sort).lowercase()

    @Test
    fun `null or blank sort yields empty list`() {
        assertTrue(rsqlSortFields(null, whitelist).isEmpty())
        assertTrue(rsqlSortFields("", whitelist).isEmpty())
        assertTrue(rsqlSortFields("  ", whitelist).isEmpty())
    }

    @Test
    fun `bare field sorts ascending`() {
        val fields = rsqlSortFields("created_at", whitelist)
        assertEquals(1, fields.size)
        assertTrue(render(fields[0]).contains("asc"), render(fields[0]))
    }

    @Test
    fun `minus prefix sorts descending`() {
        val fields = rsqlSortFields("-created_at", whitelist)
        assertEquals(1, fields.size)
        assertTrue(render(fields[0]).contains("desc"), render(fields[0]))
    }

    @Test
    fun `comma separated multi-field keeps priority order`() {
        val fields = rsqlSortFields("created_at,-username", whitelist)
        assertEquals(2, fields.size)
        assertTrue(render(fields[0]).contains("created_at"))
        assertTrue(render(fields[1]).contains("desc"))
    }

    @Test
    fun `tokens are trimmed`() {
        val fields = rsqlSortFields(" created_at , -username ", whitelist)
        assertEquals(2, fields.size)
    }

    @Test
    fun `unknown sort field is rejected`() {
        val ex = assertThrows<IllegalArgumentException> { rsqlSortFields("password_hash", whitelist) }
        assertEquals("Unknown sort field: password_hash", ex.message)
    }

    @Test
    fun `blank token is rejected`() {
        val ex = assertThrows<IllegalArgumentException> { rsqlSortFields("created_at,,username", whitelist) }
        assertEquals("sort field must not be blank", ex.message)
    }

    @Test
    fun `page clamps match standard semantics`() {
        assertEquals(1L, PageRequests.clampPage(null))
        assertEquals(1L, PageRequests.clampPage(0L))
        assertEquals(1L, PageRequests.clampPage(-3L))
        assertEquals(5L, PageRequests.clampPage(5L))
    }

    @Test
    fun `size clamps match standard semantics`() {
        assertEquals(20L, PageRequests.clampSize(null))
        assertEquals(20L, PageRequests.clampSize(0L))
        assertEquals(20L, PageRequests.clampSize(-1L))
        assertEquals(7L, PageRequests.clampSize(7L))
        assertEquals(100L, PageRequests.clampSize(100L))
        assertEquals(100L, PageRequests.clampSize(500L))
    }
}
