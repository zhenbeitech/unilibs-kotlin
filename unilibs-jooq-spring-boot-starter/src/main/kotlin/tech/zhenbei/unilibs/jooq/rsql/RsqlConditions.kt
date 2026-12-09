package tech.zhenbei.unilibs.jooq.rsql

import cz.jirutka.rsql.parser.ast.ComparisonNode
import cz.jirutka.rsql.parser.ast.LogicalNode
import cz.jirutka.rsql.parser.ast.Node
import cz.jirutka.rsql.parser.ast.OrNode
import org.jooq.Condition
import org.jooq.Field
import org.jooq.impl.DSL
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/**
 * RSQL 算子集（标准子集）。
 *
 * - [CLOSED_OPS]：封闭值域（枚举 / 状态 / 布尔），等值 + 集合；
 * - [RANGE_OPS]：可比较值域（数值 / 时间），仅范围；
 * - [TEXT_OPS]：文本，等值 / 不等 + `==*value*` contains。
 */
enum class RsqlOperator(val symbol: String) {
    EQ("=="),
    NEQ("!="),
    IN("=in="),
    OUT("=out="),
    GT("=gt="),
    GE("=ge="),
    LT("=lt="),
    LE("=le=");

    companion object {
        val CLOSED_OPS: Set<RsqlOperator> = setOf(EQ, NEQ, IN, OUT)
        val RANGE_OPS: Set<RsqlOperator> = setOf(GT, GE, LT, LE)
        val TEXT_OPS: Set<RsqlOperator> = setOf(EQ, NEQ)

        fun fromSymbol(symbol: String): RsqlOperator? = entries.firstOrNull { it.symbol == symbol }
    }
}

/** 值域种类，决定转换失败的错误文案。 */
internal enum class ValueKind { TEXT, NUMBER, BOOLEAN, DATETIME, CUSTOM }

/**
 * 单个 selector 的编译规格：目标 jOOQ 字段 + 允许算子 + 值转换器。
 *
 * selector 一律 snake_case 对齐 DB 列名；租户/空间列永远不该出现在 spec 表里
 * （租户上下文来自会话，不由查询语言表达）。
 *
 * 两种形态：
 * - 常规字段 spec（[text]/[long]/[int]/[bool]/[dateTime]/[of]）：值经 convert 后绑定到
 *   `field` 生成比较条件；
 * - 伪字段 spec（[condition]）：无后备列——selector 命中即把 (operator, args) 整体交给
 *   调用方 lambda 编译 Condition（EXISTS / JSONB / 动态扩展属性等动态 selector 用）。
 */
class RsqlFieldSpec<T : Any> private constructor(
    val field: Field<T>,
    val allowed: Set<RsqlOperator>,
    internal val kind: ValueKind,
    internal val conditionCompile: ((RsqlOperator, List<String>) -> Condition)? = null,
    internal val convert: (String) -> T
) {
    internal val textual: Boolean get() = kind == ValueKind.TEXT

    companion object {
        /** 文本字段：裸值 eq/ne，`*value*` 全包裹值 contains（大小写不敏感）。 */
        fun text(field: Field<String>, allowed: Set<RsqlOperator> = RsqlOperator.TEXT_OPS): RsqlFieldSpec<String> =
            RsqlFieldSpec(field, allowed, ValueKind.TEXT) { it }

        fun long(field: Field<Long>, allowed: Set<RsqlOperator> = RsqlOperator.CLOSED_OPS): RsqlFieldSpec<Long> =
            RsqlFieldSpec(field, allowed, ValueKind.NUMBER) { raw ->
                raw.toLongOrNull() ?: throw NumberFormatException(raw)
            }

        fun int(field: Field<Int>, allowed: Set<RsqlOperator> = RsqlOperator.CLOSED_OPS): RsqlFieldSpec<Int> =
            RsqlFieldSpec(field, allowed, ValueKind.NUMBER) { raw ->
                raw.toIntOrNull() ?: throw NumberFormatException(raw)
            }

        fun short(field: Field<Short>, allowed: Set<RsqlOperator> = RsqlOperator.CLOSED_OPS): RsqlFieldSpec<Short> =
            RsqlFieldSpec(field, allowed, ValueKind.NUMBER) { raw ->
                raw.toShortOrNull() ?: throw NumberFormatException(raw)
            }

        fun bool(field: Field<Boolean>, allowed: Set<RsqlOperator> = RsqlOperator.CLOSED_OPS): RsqlFieldSpec<Boolean> =
            RsqlFieldSpec(field, allowed, ValueKind.BOOLEAN) { raw ->
                when (raw.lowercase()) {
                    "true" -> true
                    "false" -> false
                    else -> throw IllegalArgumentException(raw)
                }
            }

        /** 时间字段：ISO-8601（`2026-01-01T00:00:00`），默认仅范围算子。 */
        fun dateTime(
            field: Field<LocalDateTime>,
            allowed: Set<RsqlOperator> = RsqlOperator.RANGE_OPS
        ): RsqlFieldSpec<LocalDateTime> =
            RsqlFieldSpec(field, allowed, ValueKind.DATETIME) { raw ->
                try {
                    LocalDateTime.parse(raw)
                } catch (_: DateTimeParseException) {
                    throw IllegalArgumentException(raw)
                }
            }

        /** 自定义转换（枚举名 → code 等）：转换失败请抛带自身文案的 IllegalArgumentException。 */
        fun <T : Any> of(
            field: Field<T>,
            allowed: Set<RsqlOperator>,
            convert: (String) -> T
        ): RsqlFieldSpec<T> = RsqlFieldSpec(field, allowed, ValueKind.CUSTOM, convert = convert)

        /**
         * 伪字段 spec（无后备列）：selector 命中且算子在白名单内时，把 (operator, args)
         * 整体交给 [compile] 编译 Condition——EXISTS / JSONB / 动态扩展属性等动态 selector 用。
         * 值转换 / contains 通配 / 文本语义均不适用；[compile] 抛出的异常原样上抛，
         * 由调用方自带 400 出口。field 为 [DSL.noField] 占位，永不进入 SQL。
         */
        fun condition(
            allowed: Set<RsqlOperator>,
            compile: (operator: RsqlOperator, args: List<String>) -> Condition
        ): RsqlFieldSpec<Nothing> {
            @Suppress("UNCHECKED_CAST")
            val noField = DSL.noField() as Field<Nothing>
            return RsqlFieldSpec(
                noField,
                allowed,
                ValueKind.CUSTOM,
                conditionCompile = compile
            ) { throw IllegalStateException("pseudo-field spec has no value converter") }
        }
    }
}

/**
 * 把 RSQL filter（全子集：AND `;` / OR `,` / 括号分组）编译为 jOOQ [Condition] 树。
 *
 * blank filter → null（不过滤）；所有值一律经 spec 转换后作为绑定参数进入 SQL，
 * selector / 算子均需在 specs 白名单内，不拼接任何 SQL 文本。
 * 错误以 [IllegalArgumentException] 抛出，文案与标准对齐。
 */
fun rsqlCondition(filter: String?, specs: Map<String, RsqlFieldSpec<*>>): Condition? {
    val root = RsqlFilters.parseAst(filter) ?: return null
    return compileNode(root, specs)
}

private fun compileNode(node: Node, specs: Map<String, RsqlFieldSpec<*>>): Condition = when (node) {
    is LogicalNode -> node.children
        .map { compileNode(it, specs) }
        .reduce { acc, next -> if (node is OrNode) acc.or(next) else acc.and(next) }

    is ComparisonNode -> compileComparison(
        node.selector,
        node.operator.symbol,
        node.arguments.map { it.toString() },
        specs
    )

    else -> throw IllegalArgumentException("Invalid RSQL filter syntax")
}

/**
 * 关键词 `q` 条件：在给定文本字段上做大小写不敏感 contains 的 OR（q 永不进入 RSQL 语法）。
 * PG 渲染 ILIKE，MySQL 由 jOOQ 仿真为 lower() like，双库行为一致。
 */
fun rsqlKeywordCondition(q: String?, vararg fields: Field<String>): Condition? {
    val value = q?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (fields.isEmpty()) return null
    val pattern = "%${escapeLike(value)}%"
    return fields.map { it.likeIgnoreCase(pattern).escape(LIKE_ESCAPE_CHAR) }
        .reduce { acc, next -> acc.or(next) }
}

// ================================ 内部实现 ================================

private const val LIKE_ESCAPE_CHAR = '!'

/** LIKE 转义：`!` 自身、`%`、`_` 以 `!` 前缀字面化。 */
internal fun escapeLike(value: String): String =
    value.replace("!", "!!").replace("%", "!%").replace("_", "!_")

private fun compileComparison(
    selector: String,
    symbol: String,
    args: List<String>,
    specs: Map<String, RsqlFieldSpec<*>>
): Condition {
    val spec = specs[selector] ?: throw IllegalArgumentException("Unknown filter selector: $selector")
    val operator = RsqlOperator.fromSymbol(symbol)
    if (operator == null || operator !in spec.allowed) {
        throw IllegalArgumentException(
            "$selector supports ${spec.allowed.joinToString(" ") { it.symbol }} only, got: $symbol"
        )
    }
    spec.conditionCompile?.let { custom -> return custom(operator, args) }
    return if (spec.textual) {
        compileText(selector, operator, args, spec.field as Field<String>)
    } else {
        @Suppress("UNCHECKED_CAST")
        compileTyped(operator, args, spec as RsqlFieldSpec<Any>, selector)
    }
}

private fun compileText(selector: String, operator: RsqlOperator, args: List<String>, field: Field<String>): Condition {
    return when (operator) {
        RsqlOperator.EQ -> {
            val hasWildcard = args[0].contains("*")
            val value = RsqlFilters.containsValue(args[0], selector)
            if (hasWildcard) {
                field.likeIgnoreCase("%${escapeLike(value)}%").escape(LIKE_ESCAPE_CHAR)
            } else {
                field.eq(value)
            }
        }

        RsqlOperator.NEQ -> {
            val hasWildcard = args[0].contains("*")
            val value = RsqlFilters.containsValue(args[0], selector)
            if (hasWildcard) {
                field.notLikeIgnoreCase("%${escapeLike(value)}%").escape(LIKE_ESCAPE_CHAR)
            } else {
                field.ne(value)
            }
        }

        RsqlOperator.IN -> field.`in`(args)
        RsqlOperator.OUT -> field.notIn(args)
        else -> throw IllegalArgumentException(
            "$selector supports ${RsqlOperator.TEXT_OPS.joinToString(" ") { it.symbol }} only, got: ${operator.symbol}"
        )
    }
}

private fun compileTyped(
    operator: RsqlOperator,
    args: List<String>,
    spec: RsqlFieldSpec<Any>,
    selector: String
): Condition {
    val values = args.map { convertValue(spec, it, selector) }
    return when (operator) {
        RsqlOperator.EQ -> spec.field.eq(values[0])
        RsqlOperator.NEQ -> spec.field.ne(values[0])
        RsqlOperator.IN -> spec.field.`in`(values)
        RsqlOperator.OUT -> spec.field.notIn(values)
        RsqlOperator.GT -> spec.field.gt(values[0])
        RsqlOperator.GE -> spec.field.ge(values[0])
        RsqlOperator.LT -> spec.field.lt(values[0])
        RsqlOperator.LE -> spec.field.le(values[0])
    }
}

private fun <T : Any> convertValue(spec: RsqlFieldSpec<T>, raw: String, selector: String): T = try {
    spec.convert(raw)
} catch (e: RuntimeException) {
    when (spec.kind) {
        ValueKind.NUMBER -> throw IllegalArgumentException("$selector expects a numeric value")
        ValueKind.BOOLEAN -> throw IllegalArgumentException("$selector expects a boolean value")
        ValueKind.DATETIME -> throw IllegalArgumentException("$selector expects an ISO-8601 datetime value")
        else -> throw e
    }
}
