package tech.zhenbei.unilibs.jooq.rsql

import cz.jirutka.rsql.parser.RSQLParser
import cz.jirutka.rsql.parser.RSQLParserException
import cz.jirutka.rsql.parser.ast.*

/**
 * RSQL filter 解析骨架（查询标准的 Kotlin 移植版，错误文案逐字对齐）。
 *
 * 双 API（R3 起支持全子集）：
 * - [parseAst]：**全子集**——AND（`;`）/ OR（`,`）/ 括号分组的完整 AST，护栏校验后返回树根，
 *   供 `rsqlCondition` 编译为 jOOQ 条件树；
 * - [parse]：legacy AND-only 平面回调（含括号分组展平），OrNode 一律拒绝——仅保留给
 *   只消费线性比较序列的旧调用方，新代码一律走 [parseAst]。
 *
 * 护栏（两 API 共用；口径对齐 RSQL_CONFORMANCE_CASES 正本）：
 * - 长度 ≤ [MAX_FILTER_LENGTH]；
 * - 节点 ≤ [MAX_NODES]——「节点」= 比较叶子数，AND/OR 组合节点不计入；
 * - 嵌套深度 ≤ [MAX_DEPTH]——以原文括号组嵌套为准（rsql-parser 会折叠冗余括号，
 *   `(((...)))` 在 AST 里不保留层级，护栏须扫原文；引号内字符不计数）。
 *
 * 通配口径（语法层）：仅 `==*value*` 全包裹 contains 形态合法，`x*` / `*x` / `*x*y`
 * 一律按语法错拒绝（standard-verbatim「Invalid RSQL filter syntax」）。
 *
 * 空 / blank filter 合法 = 不过滤，不触发任何回调。
 * 所有非法输入以 [IllegalArgumentException] 抛出，由调用方翻译为各自的 400 错误出口。
 *
 * @author zhenbei.tech
 * @since 3.6.0
 */
object RsqlFilters {

    const val MAX_FILTER_LENGTH: Int = 4096
    const val MAX_NODES: Int = 100
    const val MAX_DEPTH: Int = 8

    fun interface Visitor {
        fun comparison(selector: String, operator: String, arguments: List<String>)
    }

    /** 全子集 AST：OR（`,`）与括号分组保留树形；blank → null = 不过滤；护栏先于树返回校验。 */
    fun parseAst(filter: String?): Node? {
        val root = parseRoot(filter) ?: return null
        ensureComplexity(root, intArrayOf(0), 0)
        return root
    }

    fun parse(filter: String?, visitor: Visitor) {
        val root = parseRoot(filter) ?: return
        walk(root, visitor, intArrayOf(0), 0)
    }

    private fun parseRoot(filter: String?): Node? {
        if (filter.isNullOrBlank()) return null
        if (filter.length > MAX_FILTER_LENGTH || maxGroupDepth(filter) > MAX_DEPTH) {
            throw IllegalArgumentException("filter is too complex")
        }
        val root = try {
            RSQLParser().parse(filter)
        } catch (_: RSQLParserException) {
            throw IllegalArgumentException("Invalid RSQL filter syntax")
        }
        ensureWildcardShape(root)
        return root
    }

    /** 节点口径 = 比较叶子数（AND/OR 组合节点不计入）；深度护栏双保险（AST 层 + 原文括号层）。 */
    private fun ensureComplexity(node: Node, nodes: IntArray, depth: Int) {
        if (depth > MAX_DEPTH) {
            throw IllegalArgumentException("filter is too complex")
        }
        when (node) {
            is ComparisonNode -> if (++nodes[0] > MAX_NODES) {
                throw IllegalArgumentException("filter is too complex")
            }

            is LogicalNode -> node.children.forEach { ensureComplexity(it, nodes, depth + 1) }
            else -> throw IllegalArgumentException("Invalid RSQL filter syntax")
        }
    }

    private fun walk(node: Node, visitor: Visitor, nodes: IntArray, depth: Int) {
        if (depth > MAX_DEPTH) {
            throw IllegalArgumentException("filter is too complex")
        }
        when (node) {
            is AndNode -> node.forEach { walk(it, visitor, nodes, depth + 1) }
            is OrNode -> throw IllegalArgumentException(
                "Cross-field OR is not supported; use =in= for multi-value fields"
            )

            is ComparisonNode -> {
                if (++nodes[0] > MAX_NODES) {
                    throw IllegalArgumentException("filter is too complex")
                }
                visitor.comparison(
                    node.selector,
                    node.operator.symbol,
                    node.arguments.map { it.toString() }
                )
            }

            else -> throw IllegalArgumentException("Invalid RSQL filter syntax")
        }
    }

    /** 语法层通配形状校验：非 `*value*` 全包裹形态（x* / *x / *x*y）按语法错拒绝。 */
    private fun ensureWildcardShape(node: Node) {
        when (node) {
            is LogicalNode -> node.children.forEach(::ensureWildcardShape)
            is ComparisonNode -> node.arguments.forEach { arg ->
                val raw = arg.toString()
                if (raw.contains("*") && !isContainsForm(raw)) {
                    throw IllegalArgumentException("Invalid RSQL filter syntax")
                }
            }

            else -> throw IllegalArgumentException("Invalid RSQL filter syntax")
        }
    }

    /** `*value*` 全包裹形态（内层非空且不含 `*`）——子集文法仅允许的通配摆法。 */
    private fun isContainsForm(raw: String): Boolean =
        raw.length > 2 && raw.startsWith("*") && raw.endsWith("*") &&
                !raw.substring(1, raw.length - 1).contains("*")

    /** 原文括号组嵌套深度（引号内不计数，`\` 转义仅引号内生效）。 */
    internal fun maxGroupDepth(filter: String): Int {
        var depth = 0
        var max = 0
        var quote: Char? = null
        var i = 0
        while (i < filter.length) {
            val c = filter[i]
            when {
                quote != null -> if (c == '\\') i++ else if (c == quote) quote = null
                c == '\'' || c == '"' -> quote = c
                c == '(' -> max = maxOf(max, ++depth)
                c == ')' -> depth--
            }
            i++
        }
        return max
    }

    /**
     * 通配符取值：
     * - 不含 `*` 的裸值原样返回（调用方按 eq 处理）；
     * - `*value*` 全包裹形式返回内层文本（调用方按 contains 处理）；
     * - 其余任何 `*` 摆法（前缀 / 后缀 / 内嵌 / `**`）一律拒绝。
     *
     * 注：解析层（[parseAst]/[parse]）已按语法口径先行拒绝非全包裹形态，本方法的
     * 指引文案仅作为直接调用方的兜底。
     */
    fun containsValue(raw: String, selector: String): String {
        if (!raw.contains("*")) return raw
        if (isContainsForm(raw)) return raw.substring(1, raw.length - 1)
        throw IllegalArgumentException("RSQL wildcard is restricted to contains syntax: $selector==*value*")
    }

    /**
     * legacy 单值参数 → RSQL 片段并入 filter（合并哲学：合并而非拒绝）。
     * null / blank 片段被忽略；全部为空时返回 null（= 不过滤）。
     */
    fun merge(base: String?, fragments: Iterable<String?>): String? {
        val parts = buildList {
            base?.takeIf { it.isNotBlank() }?.let(::add)
            fragments.forEach { it?.takeIf { f -> f.isNotBlank() }?.let(::add) }
        }
        return parts.joinToString(";").takeIf { it.isNotEmpty() }
    }
}
