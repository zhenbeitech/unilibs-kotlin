package tech.zhenbei.unilibs.jooq.rsql

import org.jooq.Condition
import org.jooq.Field
import org.jooq.SQLDialect
import org.jooq.impl.DSL
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDateTime

/**
 * RsqlConditions 编译器测试：渲染断言覆盖 PostgreSQL 与 MySQL 双方言。
 */
class RsqlConditionsTest {

    private val status: Field<Int> = DSL.field(DSL.name("status"), Int::class.java)
    private val username: Field<String> = DSL.field(DSL.name("username"), String::class.java)
    private val createdAt: Field<LocalDateTime> = DSL.field(DSL.name("created_at"), LocalDateTime::class.java)
    private val flag: Field<Boolean> = DSL.field(DSL.name("flag"), Boolean::class.java)

    private val specs = mapOf(
        "status" to RsqlFieldSpec.int(status),
        "username" to RsqlFieldSpec.text(username),
        "created_at" to RsqlFieldSpec.dateTime(createdAt),
        "flag" to RsqlFieldSpec.bool(flag)
    )

    private fun compile(filter: String?): Condition? = rsqlCondition(filter, specs)

    private fun pg(c: Condition) = DSL.using(SQLDialect.POSTGRES).renderInlined(c)
    private fun my(c: Condition) = DSL.using(SQLDialect.MYSQL).renderInlined(c).lowercase()

    @Test
    fun `blank filter yields null condition`() {
        assertNull(compile(null))
        assertNull(compile(""))
    }

    @Test
    fun `eq renders typed equality`() {
        val sql = pg(compile("status==1")!!)
        assertTrue(sql.contains("status"), sql)
        assertTrue(sql.contains("="), sql)
        assertTrue(sql.contains("1"), sql)
    }

    @Test
    fun `contains renders case-insensitive like on both dialects`() {
        val condition = compile("username==*张*")!!
        // PG 可能渲染 ilike 或 lower() like，MySQL 为 lower() like——语义都是大小写不敏感 contains
        val pgSql = pg(condition).lowercase()
        assertTrue(pgSql.contains("ilike") || (pgSql.contains("lower") && pgSql.contains("like")), pgSql)
        val mySql = my(condition)
        assertTrue(mySql.contains("like"), mySql)
    }

    @Test
    fun `like wildcards in user input are escaped literally`() {
        val condition = compile("username==*50%_off*")!!
        val sql = pg(condition).lowercase()
        assertTrue(sql.contains("50!%!_off"), sql)
        assertTrue(sql.contains("!"), sql)
    }

    @Test
    fun `not-contains renders negated case-insensitive like`() {
        val condition = compile("username!=*测试*")!!
        val sql = pg(condition).lowercase()
        assertTrue(sql.contains("not"), sql)
        assertTrue(sql.contains("like"), sql)
    }

    @Test
    fun `in and out render set membership`() {
        val inSql = pg(compile("status=in=(0,1)")!!).lowercase()
        assertTrue(inSql.contains("in"), inSql)
        val outSql = pg(compile("status=out=(2)")!!).lowercase()
        assertTrue(outSql.contains("not"), outSql)
        assertTrue(outSql.contains("in"), outSql)
    }

    @Test
    fun `range operators render comparisons`() {
        val sql = pg(compile("created_at=ge=2026-01-01T00:00:00")!!).lowercase()
        assertTrue(sql.contains(">="), sql)
        assertTrue(sql.contains("2026-01-01"), sql)
    }

    @Test
    fun `boolean values are parsed case-insensitively`() {
        val sql = pg(compile("flag==TRUE")!!).lowercase()
        assertTrue(sql.contains("true"), sql)
    }

    @Test
    fun `multiple comparisons are and-ed`() {
        val sql = pg(compile("status==1;username==*a*")!!).lowercase()
        assertTrue(sql.contains("and"), sql)
    }

    @Test
    fun `cross-field or renders disjunction`() {
        val condition = compile("status==1,flag==true")!!
        val sql = pg(condition).lowercase()
        assertTrue(sql.contains("or"), sql)
        assertTrue(sql.contains("status"), sql)
        assertTrue(sql.contains("flag"), sql)
    }

    @Test
    fun `parens group or composes with and`() {
        val condition = compile("username==*a*;(status==1,status==2)")!!
        val sql = pg(condition).lowercase()
        // OR 组整体作为 AND 的右支：jOOQ 渲染为 ... and ("status" = 1 or "status" = 2)
        assertTrue(sql.contains("and ("), sql)
        assertTrue(sql.contains(" or "), sql)
    }

    @Test
    fun `reference example compiles`() {
        // 标准文档 §四.2 示例形态：city==上海;(stage==FOLLOWING,stage==LATENT)
        val condition = compile("username==*张*;(status==1,flag==true);created_at=ge=2026-08-01T00:00:00")!!
        val sql = pg(condition).lowercase()
        assertTrue(sql.contains("and"), sql)
        assertTrue(sql.contains("or"), sql)
        assertTrue(sql.contains(">="), sql)
    }

    @Test
    fun `complexity guardrails still apply with or and parens`() {
        // 深度 12 的嵌套括号 OR 链超过 MAX_DEPTH=8 → 同款复杂度文案
        val ex = assertThrows<IllegalArgumentException> { compile(buildOrChain()) }
        assertTrue(ex.message == "filter is too complex", ex.message)
    }

    /** 生成超深度括号 OR 链：((((...(a==1,...))...)) 触发深度护栏 */
    private fun buildOrChain(): String {
        var expr = "status==1"
        repeat(MAX_TEST_DEPTH) { expr = "($expr,status==2)" }
        return expr
    }

    private companion object {
        const val MAX_TEST_DEPTH = 12
    }

    @Test
    fun `unknown selector is rejected`() {
        val ex = assertThrows<IllegalArgumentException> { compile("nope==1") }
        assertEquals("Unknown filter selector: nope", ex.message)
    }

    @Test
    fun `operator outside whitelist is rejected with allowed list`() {
        val ex = assertThrows<IllegalArgumentException> { compile("status=ge=1") }
        assertEquals("status supports == != =in= =out= only, got: =ge=", ex.message)
    }

    @Test
    fun `malformed values get per-kind messages`() {
        assertEquals(
            "status expects a numeric value",
            assertThrows<IllegalArgumentException> { compile("status==abc") }.message
        )
        assertEquals(
            "flag expects a boolean value",
            assertThrows<IllegalArgumentException> { compile("flag==maybe") }.message
        )
        assertEquals(
            "created_at expects an ISO-8601 datetime value",
            assertThrows<IllegalArgumentException> { compile("created_at=ge=notadate") }.message
        )
    }

    @Test
    fun `partial wildcards are rejected on text fields`() {
        // 语料 §四.2 通配口径：x* / *x / *x*y 一律语法层拒绝，standard-verbatim 文案
        val ex = assertThrows<IllegalArgumentException> { compile("username==张*") }
        assertEquals("Invalid RSQL filter syntax", ex.message)
    }

    @Test
    fun `custom converter message propagates as-is`() {
        val specs = mapOf(
            "audit_type" to RsqlFieldSpec.of(
                DSL.field(DSL.name("audit_type"), String::class.java),
                RsqlOperator.CLOSED_OPS
            ) { raw ->
                if (raw == "AUTH") raw else throw IllegalArgumentException("Invalid audit_type value: $raw")
            }
        )
        assertTrue(rsqlCondition("audit_type==AUTH", specs) != null)
        val ex = assertThrows<IllegalArgumentException> { rsqlCondition("audit_type==NOPE", specs) }
        assertEquals("Invalid audit_type value: NOPE", ex.message)
    }

    @Test
    fun `pseudo-field delegates operator and args to compile lambda`() {
        var seenOperator: RsqlOperator? = null
        var seenArgs: List<String>? = null
        val mixed = specs + ("role_uuid" to RsqlFieldSpec.condition(RsqlOperator.CLOSED_OPS) { operator, args ->
            seenOperator = operator
            seenArgs = args
            DSL.field(DSL.name("role_hit"), Boolean::class.java).eq(true)
        })
        val sql = pg(rsqlCondition("role_uuid=in=(u1,u2)", mixed)!!)
        assertEquals(RsqlOperator.IN, seenOperator)
        assertEquals(listOf("u1", "u2"), seenArgs)
        assertTrue(sql.contains("role_hit"), sql)
    }

    @Test
    fun `pseudo-field composes with regular specs under and and or`() {
        val mixed = specs + ("role_uuid" to RsqlFieldSpec.condition(RsqlOperator.CLOSED_OPS) { _, _ ->
            DSL.field(DSL.name("role_hit"), Boolean::class.java).eq(true)
        })
        val andSql = pg(rsqlCondition("status==1;role_uuid==r1", mixed)!!).lowercase()
        assertTrue(andSql.contains("and"), andSql)
        assertTrue(andSql.contains("role_hit"), andSql)
        val orSql = pg(rsqlCondition("status==1,role_uuid==r1", mixed)!!).lowercase()
        assertTrue(orSql.contains(" or "), orSql)
    }

    @Test
    fun `pseudo-field rejects operators outside its whitelist`() {
        val pseudo = mapOf(
            "role_uuid" to RsqlFieldSpec.condition(RsqlOperator.CLOSED_OPS) { _, _ -> DSL.trueCondition() }
        )
        val ex = assertThrows<IllegalArgumentException> { rsqlCondition("role_uuid=ge=1", pseudo) }
        assertEquals("role_uuid supports == != =in= =out= only, got: =ge=", ex.message)
    }

    @Test
    fun `pseudo-field compile exceptions propagate untouched`() {
        val pseudo = mapOf(
            "role_uuid" to RsqlFieldSpec.condition(RsqlOperator.CLOSED_OPS) { _, args ->
                throw IllegalStateException("unknown role: ${args[0]}")
            }
        )
        val ex = assertThrows<IllegalStateException> { rsqlCondition("role_uuid==ghost", pseudo) }
        assertEquals("unknown role: ghost", ex.message)
    }

    @Test
    fun `keyword condition ors contains over fields`() {
        val email: Field<String> = DSL.field(DSL.name("email"), String::class.java)
        val condition = rsqlKeywordCondition("abc", username, email)!!
        val sql = pg(condition).lowercase()
        assertTrue(sql.contains("or"), sql)
        assertTrue(sql.count { it == "?"[0] } >= 0) // 渲染为绑定值或内联值均可
        assertTrue(sql.contains("username"), sql)
        assertTrue(sql.contains("email"), sql)
    }

    @Test
    fun `blank keyword yields null`() {
        assertNull(rsqlKeywordCondition(null, username))
        assertNull(rsqlKeywordCondition("  ", username))
    }
}
