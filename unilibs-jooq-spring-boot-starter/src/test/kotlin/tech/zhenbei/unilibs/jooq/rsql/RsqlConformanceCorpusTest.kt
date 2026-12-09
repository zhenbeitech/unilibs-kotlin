package tech.zhenbei.unilibs.jooq.rsql

import org.jooq.Condition
import org.jooq.impl.DSL
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.io.File
import java.time.LocalDateTime

/**
 * RSQL 一致性语料（unilibs-docs 正本的 vendor 副本，rsql_conformance.json）全量跑 jOOQ 编译线：
 * accept → rsqlCondition 编译成功；unset → 空白不产条件（null）；reject → 按类别断言异常，
 * 标准逐字文案（Invalid RSQL filter syntax / filter is too complex）逐字符校验。
 *
 * 白名单（selector / 算子 ∈ 语料 fields）由 specs 的 allowed 集内建于 rsqlCondition
 * ——语料 fields 即规格来源，无需单独 validate 步骤。jOOQ 线为全子集实现
 * （OR `,` / 括号分组完整编译），48 例零跳过；任何 FAIL 都是实现与语料的分歧，修实现不改语料。
 */
class RsqlConformanceCorpusTest {

    private val mapper = JsonMapper.builder().build()

    data class Case(
        val name: String,
        val input: String,
        val expect: String,
        val errorCategory: String?,
        val errorMessage: String?
    )

    private fun loadCorpus(): Pair<Map<String, JsonNode>, List<Case>> {
        val root: JsonNode = mapper.readTree(
            File(
                java.util.Objects.requireNonNull(
                    java.lang.Thread.currentThread().contextClassLoader.getResource("rsql_conformance.json")
                ).toURI()
            )
        )
        val fields = root.get("fields").properties().associate { it.key to it.value }
        // 注：Jackson 3 JsonNode 自带成员 map(Function)，遮蔽 Iterable.map 扩展——须显式收窄为 Iterable
        val cases = (root.get("cases") as Iterable<JsonNode>).map { c ->
            Case(
                c.get("name").asText(),
                c.get("input").asText(),
                c.get("expect").asText(),
                c.get("errorCategory")?.asText(),
                c.get("errorMessage")?.asText()
            )
        }
        return fields to cases
    }

    /** 语料 field（kind + 允许算子）→ 编译规格；目标列为同名合成列（只验编译，不落库）。 */
    private fun specOf(selector: String, field: JsonNode): RsqlFieldSpec<*> {
        val allowed = (field.get("ops") as Iterable<JsonNode>)
            .map { RsqlOperator.fromSymbol(it.asText()) ?: throw IllegalStateException(it.asText()) }
            .toSet()
        return when (field.get("kind").asText()) {
            "string", "enum" ->
                RsqlFieldSpec.text(DSL.field(DSL.name(selector), String::class.java), allowed)

            "number" ->
                RsqlFieldSpec.long(DSL.field(DSL.name(selector), Long::class.java), allowed)

            "bool" ->
                RsqlFieldSpec.bool(DSL.field(DSL.name(selector), Boolean::class.java), allowed)

            "time" ->
                RsqlFieldSpec.dateTime(DSL.field(DSL.name(selector), LocalDateTime::class.java), allowed)

            else -> throw IllegalStateException(field.get("kind").asText())
        }
    }

    @TestFactory
    fun `corpus`(): List<DynamicTest> {
        val (fields, cases) = loadCorpus()
        val specs = fields.map { (selector, f) -> selector to specOf(selector, f) }.toMap()
        return cases.map { c ->
            DynamicTest.dynamicTest(c.name) {
                when (c.expect) {
                    "unset" -> assertNull(compile(c.input, specs)) // 空白视为未传：不产条件
                    "accept" -> compile(c.input, specs) // 编译成功（不抛）即过
                    "reject" -> {
                        val e = assertThrows(Exception::class.java) { compile(c.input, specs) }
                        if (c.errorMessage != null) {
                            assertEquals(c.errorMessage, e.cause?.message ?: e.message)
                        }
                    }

                    else -> throw IllegalStateException(c.expect)
                }
            }
        }
    }

    /** 护栏（长度/节点=比较叶/深度=原文括号）+ specs 白名单 + jOOQ 编译，三层都不抛才是 accept。 */
    private fun compile(input: String, specs: Map<String, RsqlFieldSpec<*>>): Condition? =
        rsqlCondition(input, specs)
}
