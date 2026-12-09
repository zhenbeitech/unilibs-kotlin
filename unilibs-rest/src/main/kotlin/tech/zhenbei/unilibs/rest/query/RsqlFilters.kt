package tech.zhenbei.unilibs.rest.query

import cz.jirutka.rsql.parser.RSQLParser
import cz.jirutka.rsql.parser.ast.AndNode
import cz.jirutka.rsql.parser.ast.ComparisonNode
import cz.jirutka.rsql.parser.ast.Node
import cz.jirutka.rsql.parser.ast.OrNode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/**
 * RSQL filter 参数（docs/REST_API_STANDARD.md §四.2）的共享解析骨架：语法解析、复杂度护栏、
 * 顶层 AND 语义遍历。各资源 adapter 只需提供 selector→条件的映射 [parse]，不再各自复制解析与护栏代码。
 *
 * 约束（与规范一致，口径对齐 RSQL_CONFORMANCE_CASES 正本）：长度 ≤ 4096；
 * 节点 ≤ 100（「节点」= 比较叶子数，AND/OR 组合节点不计入）；深度 ≤ 8（以原文括号组
 * 嵌套为准——rsql-parser 折叠冗余括号，护栏须扫原文，引号内不计数）；通配口径仅
 * `==*value*` 全包裹 contains 合法，`x*` / `*x` / `*x*y` 一律
 * 语法层拒绝（standard-verbatim）。顶层 AND。文法允许的 OR（`,`）
 * 仅支持「同字段 + 包含极性（== / =in=）」的值并组——骨架将其无损归约为一次
 * `=in=` 回调（`s==a,s==b ≡ s=in=(a,b)`，各 adapter 的 include 集合并即 OR 语义）；
 * 跨字段 OR、组内含 !=/=out=、OR 组内嵌套组、通配 contains 一律拒绝（fail-closed 带指引），
 * 字段内多值首选 =in=。
 *
 * 2026-10-28 自 Java 逐字转写 Kotlin：object + @JvmStatic 保 Java 宿主静态调用形态，
 * [Visitor] 转 fun interface（Java 匿名实现不变，Kotlin 侧可直接 lambda）。
 */
object RsqlFilters {

    const val MAX_FILTER_LENGTH: Int = 4096

    const val MAX_NODES: Int = 100

    const val MAX_DEPTH: Int = 8

    /**
     * 每个 Comparison 节点的回调；实现把 (selector, symbol, arguments) 编译进自己的 criteria。
     */
    fun interface Visitor {

        fun comparison(selector: String, operator: String, arguments: List<String>)
    }

    /**
     * filter 为 null/空白时不回调（不过滤）；语法错/超限抛 IllegalArgumentException。
     */
    @JvmStatic
    fun parse(filter: String?, visitor: Visitor) {
        if (filter == null || filter.isBlank()) {
            return
        }
        if (filter.length > MAX_FILTER_LENGTH || maxGroupDepth(filter) > MAX_DEPTH) {
            throw IllegalArgumentException("filter is too complex")
        }

        val root: Node = try {
            RSQLParser().parse(filter)
        } catch (e: cz.jirutka.rsql.parser.RSQLParserException) {
            throw IllegalArgumentException("Invalid RSQL filter syntax")
        }

        ensureWildcardShape(root)

        walk(root, visitor, intArrayOf(0), 0)
    }

    /**
     * nodes[0] 为跨整个表达式的共享计数——节点口径 = 比较叶子数（AND/OR 组合节点不计入，
     * §四.2 护栏口径）；depth 为组嵌套层数（子组 +1，深度护栏在此与原文括号层双保险）。
     */
    private fun walk(node: Node, visitor: Visitor, nodes: IntArray, depth: Int) {
        if (depth > MAX_DEPTH) {
            throw IllegalArgumentException("filter is too complex")
        }
        if (node is AndNode) {
            for (child in node) {
                walk(child, visitor, nodes, depth + 1)
            }
            return
        }
        if (node is OrNode) {
            reduceSameFieldOr(node, visitor, nodes, depth + 1)
            return
        }

        val comparison = node as ComparisonNode
        if (++nodes[0] > MAX_NODES) {
            throw IllegalArgumentException("filter is too complex")
        }
        val arguments = comparison.arguments.map { it.toString() }
        visitor.comparison(comparison.selector, comparison.operator.symbol, arguments)
    }

    /**
     * 语法层通配形状校验：仅 `*value*` 全包裹形态合法，`x*` / `*x` /
     * `*x*y` 一律按语法错拒绝（standard-verbatim，§四.2 通配口径）。
     */
    private fun ensureWildcardShape(node: Node) {
        if (node is AndNode) {
            node.forEach { ensureWildcardShape(it) }
            return
        }
        if (node is OrNode) {
            node.forEach { ensureWildcardShape(it) }
            return
        }
        val comparison = node as ComparisonNode
        for (argument in comparison.arguments) {
            val raw = argument.toString()
            if (raw.contains("*") && !isContainsForm(raw)) {
                throw IllegalArgumentException("Invalid RSQL filter syntax")
            }
        }
    }

    /**
     * `*value*` 全包裹形态（内层非空且不含 `*`）——子集文法仅允许的通配摆法。
     */
    private fun isContainsForm(raw: String): Boolean =
        raw.length > 2 && raw.startsWith("*") && raw.endsWith("*") &&
            !raw.substring(1, raw.length - 1).contains("*")

    /**
     * 原文括号组嵌套深度（引号内不计数，反斜杠转义仅引号内生效）。
     */
    @JvmStatic
    fun maxGroupDepth(filter: String): Int {
        var depth = 0
        var max = 0
        var quote: Char? = null
        var i = 0
        while (i < filter.length) {
            val c = filter[i]
            if (quote != null) {
                if (c == '\\') {
                    i++
                } else if (c == quote) {
                    quote = null
                }
            } else if (c == '\'' || c == '"') {
                quote = c
            } else if (c == '(') {
                depth++
                max = maxOf(max, depth)
            } else if (c == ')') {
                depth--
            }
            i++
        }
        return max
    }

    /**
     * 同字段「包含极性」OR 组归约为一次 `=in=` 回调：扁平 Visitor（顶层 AND 语义）
     * 表达不了任意 OR，但 `s==a,s==b ≡ s=in=(a,b)` 对各 adapter 的 include
     * 集合并语义无损。组内出现 !=/=out=、嵌套组、通配 contains、跨字段 → IllegalArgumentException
     * （调用方转 400，带改写指引）。
     */
    private fun reduceSameFieldOr(orNode: OrNode, visitor: Visitor, nodes: IntArray, childDepth: Int) {
        var selector: String? = null
        val values = ArrayList<String>()
        for (child in orNode) {
            if (childDepth > MAX_DEPTH || ++nodes[0] > MAX_NODES) {
                throw IllegalArgumentException("filter is too complex")
            }
            if (child !is ComparisonNode) {
                throw IllegalArgumentException(
                    "OR groups must be flat same-field value unions; use =in= for multi-value fields"
                )
            }
            val operator = child.operator.symbol
            if (operator != "==" && operator != "=in=") {
                throw IllegalArgumentException(
                    "OR is only supported over ==/=in= of one field; use =in= for multi-value fields, got: $operator"
                )
            }
            if (selector == null) {
                selector = child.selector
            } else if (selector != child.selector) {
                throw IllegalArgumentException(
                    "Cross-field OR is not supported; use =in= for multi-value fields"
                )
            }
            for (argument in child.arguments) {
                val raw = argument.toString()
                if (raw.contains("*")) {
                    throw IllegalArgumentException(
                        "Wildcard contains is not supported inside OR groups: ${selector}==*value*"
                    )
                }
                values.add(raw)
            }
        }
        // 空 OrNode 由文法保证不可达；!! 对齐 Java 版此处对 null 的天然 NPE
        visitor.comparison(selector!!, "=in=", values)
    }

    /**
     * ==*value* → 包含子串；裸值原样；其余通配形态抛错。解析层已先行拒绝非全包裹形态
     * （语法口径），本方法的指引文案仅作为直接调用方的兜底。
     */
    @JvmStatic
    fun containsValue(raw: String, selector: String): String {
        if (isContainsForm(raw)) {
            return raw.substring(1, raw.length - 1)
        }
        if (raw.contains("*")) {
            throw IllegalArgumentException(
                "RSQL wildcard is restricted to contains syntax: ${selector}==*value*"
            )
        }
        return raw
    }

    @JvmStatic
    fun requireEquals(operator: String, selector: String): String {
        if (operator != "==") {
            throw IllegalArgumentException("$selector only supports ==, got: $operator")
        }
        return operator
    }

    @JvmStatic
    fun requireLong(raw: String, selector: String): Long =
        try {
            raw.toLong()
        } catch (e: NumberFormatException) {
            throw IllegalArgumentException("$selector expects a numeric value")
        }

    /**
     * 操作符极性：`==/=in=` → true（include 集）；`!=/=out=` → false（exclude 集）；
     * 其他操作符 → IllegalArgumentException（调用方转 400）。
     */
    @JvmStatic
    fun includePolarity(operator: String, selector: String): Boolean =
        when (operator) {
            "==", "=in=" -> true
            "!=", "=out=" -> false
            else -> throw IllegalArgumentException("$selector supports == != =in= =out= only, got: $operator")
        }

    /**
     * 时间/数值字段的比较算子六件套（§四.2：数值/时间允许比较符）。
     */
    private val COMPARISON_OPERATORS = listOf("==", "!=", "=gt=", "=ge=", "=lt=", "=le=")

    /**
     * 时间/数值字段的算子白名单（§四.2：数值/时间允许比较符六件套）。
     */
    @JvmStatic
    fun requireRangeOperator(operator: String, selector: String) {
        requireRangeOperator(operator, selector, COMPARISON_OPERATORS)
    }

    /**
     * 允许集变体：调用方按自身可表达的算子集传入（如两界区间模型不含 `!=` 时传五件套），
     * 报错文案与实际放行集一致——探错客户端不再看到矛盾的允许清单。
     */
    @JvmStatic
    fun requireRangeOperator(operator: String, selector: String, allowed: List<String>) {
        if (!allowed.contains(operator)) {
            throw IllegalArgumentException(
                "$selector supports ${allowed.joinToString(" ")} only, got: $operator"
            )
        }
    }

    /**
     * 时间字面量（§五.4 ISO-8601）：带 Z 的 Instant 直取；无时区 naive 形态
     * （日期时间/纯日期）按服务器本地时区解析（2026-10-28 R5 对齐修正：原按
     * UTC——body 与 filter 对同一字面量取值差一个时区偏移，随 Go 家族同批修正
     * 为同口径；纯日期取当日零点）。
     */
    @JvmStatic
    fun requireInstant(raw: String, selector: String): Instant {
        try {
            return Instant.parse(raw)
        } catch (ignored: DateTimeParseException) {
            // fall through
        }
        try {
            return LocalDateTime.parse(raw).atZone(ZoneId.systemDefault()).toInstant()
        } catch (ignored: DateTimeParseException) {
            // fall through
        }
        try {
            return LocalDate.parse(raw).atStartOfDay(ZoneId.systemDefault()).toInstant()
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("$selector expects an ISO-8601 time, got: $raw")
        }
    }
}
