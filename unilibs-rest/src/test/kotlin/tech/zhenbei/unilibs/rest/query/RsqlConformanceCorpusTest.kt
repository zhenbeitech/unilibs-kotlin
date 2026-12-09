package tech.zhenbei.unilibs.rest.query

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * RSQL 一致性语料（unilibs-docs 正本的 vendor 副本，rsql_conformance.json）全量跑 iam 共享骨架。
 * 语料 fields 即白名单（selector→kind+ops）；骨架自身职责（语法、护栏、同字段 OR 归约）由
 * [RsqlFilters.parse] 直接行使，runner 在 Visitor 内做 selector/算子/值格式三层过料校验
 * （adapter 侧职责面，Task 6 落库到 adapter 用例），行为断言与语料 expect 一致。
 *
 * 显式 skip 清单（iam 子集：顶层 AND + 仅同字段 OR 归约，骨架 fail-closed 保留不变）：
 *  - `parens-group-and`（AND 组 OR stage 的顶层跨字段 OR）——跨字段 OR 超出骨架
 *    文档化子集，`Assumptions.assumeTrue(false, "iam subset: same-field OR only")`；
 *    语料正本不改（jOOQ/Go/TS 全量通过）。
 *
 * `or-grouped-mixed`（AST 为 AND[name, OR[status,status]]）自 2026-10-06 起转实跑：
 * 骨架 walk 对 AND 子节点分派、OR 子节点走 reduceSameFieldOr 同字段归约，与
 * `or-same-field` 同路，按 expect=accept 全量断言。其余 47 例全量按 expect 断言；
 * whitelist/valueFormat 类 reject 由 runner 过料校验承担（brief 注记：runner 内先做过料
 * 校验再断言）。
 */
class RsqlConformanceCorpusTest {

    private val mapper = ObjectMapper()

    data class Field(val kind: String, val ops: Set<String>)

    data class Call(val selector: String, val operator: String, val arguments: List<String>)

    @TestFactory
    fun corpus(): List<DynamicTest> {
        val root: JsonNode = mapper.readTree(
            File(
                requireNotNull(Thread.currentThread().contextClassLoader.getResource("rsql_conformance.json")).toURI()
            )
        )
        val fields = LinkedHashMap<String, Field>()
        root.get("fields").properties().forEach { (key, value) ->
            val ops = HashSet<String>()
            value.get("ops").forEach { op -> ops.add(op.asText()) }
            fields[key] = Field(value.get("kind").asText(), ops)
        }

        val tests = ArrayList<DynamicTest>()
        root.get("cases").forEach { c ->
            val name = c.get("name").asText()
            val input = c.get("input").asText()
            val expect = c.get("expect").asText()
            val errorMessage = if (c.hasNonNull("errorMessage")) c.get("errorMessage").asText() else null
            tests.add(DynamicTest.dynamicTest(name) { runCase(name, input, expect, errorMessage, fields) })
        }
        return tests
    }

    private fun runCase(name: String, input: String, expect: String, errorMessage: String?, fields: Map<String, Field>) {
        when (name) {
            // 归约等价断言：s==a,s==b ≡ 一次 =in= 回调（骨架无损归约，fail-closed 不变）
            "or-same-field" -> assertReduction(input, fields)
            // or-grouped-mixed 不再 skip：AND 子组分派 + OR 子组同字段归约，走 default 实跑
            // 跳过清单见类头注释：iam 子集 = 顶层 AND + 仅同字段 OR
            "parens-group-and" -> Assumptions.assumeTrue(false, "iam subset: same-field OR only")
            else -> {
                val calls = ArrayList<Call>()
                when (expect) {
                    "unset" -> {
                        RsqlFilters.parse(input, validatingVisitor(fields, calls))
                        Assertions.assertTrue(calls.isEmpty(), "blank filter must not call back: $input")
                    }

                    "accept" -> RsqlFilters.parse(input, validatingVisitor(fields, calls))

                    "reject" -> {
                        val e = Assertions.assertThrows(
                            IllegalArgumentException::class.java
                        ) { RsqlFilters.parse(input, validatingVisitor(fields, calls)) }
                        if (errorMessage != null) {
                            Assertions.assertEquals(errorMessage, e.message)
                        }
                    }

                    else -> throw IllegalStateException(expect)
                }
            }
        }
    }

    /**
     * 过料校验 Visitor（语料 fields 即白名单）：selector 已登记、算子在字段 ops 集、
     * 值按 kind 走骨架 helper（containsValue / requireInstant / requireLong / 布尔字面量）。
     * 违例抛 IllegalArgumentException——accept 例静默通过，reject 例即断言的异常源。
     */
    private fun validatingVisitor(fields: Map<String, Field>, calls: MutableList<Call>): RsqlFilters.Visitor =
        RsqlFilters.Visitor { selector, operator, args ->
            val field = fields[selector] ?: throw IllegalArgumentException("Unknown filter selector: $selector")
            if (!field.ops.contains(operator)) {
                throw IllegalArgumentException("$selector does not allow $operator")
            }
            when (field.kind) {
                "string" -> args.forEach { RsqlFilters.containsValue(it, selector) }
                "time" -> args.forEach { RsqlFilters.requireInstant(it, selector) }
                "number" -> args.forEach { RsqlFilters.requireLong(it, selector) }
                "bool" -> args.forEach { a ->
                    if (a != "true" && a != "false") {
                        throw IllegalArgumentException("$selector expects a boolean value")
                    }
                }

                else -> {} // enum：闭值域由资源方约束，语法层无格式校验
            }
            calls.add(Call(selector, operator, args))
        }

    /**
     * or-same-field 归约等价：visitor 恰收到一次 (status, "=in=", [active, deleted])。
     */
    private fun assertReduction(input: String, fields: Map<String, Field>) {
        val calls = ArrayList<Call>()
        RsqlFilters.parse(input, validatingVisitor(fields, calls))
        Assertions.assertEquals(
            listOf(Call("status", "=in=", listOf("active", "deleted"))),
            calls
        )
    }

    @Test
    fun requireInstantAcceptsNoTimezoneForm() {
        // §五.4：无时区 naive 形态按服务器本地时区解析（2026-10-28 R5 对齐修正，
        // 原 UTC——body 与 filter 同字面量取值相等性见 RsqlFiltersTest 同名用例）
        Assertions.assertEquals(
            LocalDateTime.parse("2026-08-01T00:00:00")
                .atZone(ZoneId.systemDefault()).toInstant(),
            RsqlFilters.requireInstant("2026-08-01T00:00:00", "created_at")
        )
    }
}
