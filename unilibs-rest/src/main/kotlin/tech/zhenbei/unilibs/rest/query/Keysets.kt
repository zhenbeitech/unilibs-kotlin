package tech.zhenbei.unilibs.rest.query

/**
 * cursor 键序与当前排序不匹配（键数 ≠ 排序数、键值为 null）——恒 400 invalid
 * cursor 语义（标准 §四.5：客户端重拉首页，不降级），区别于
 * [KeysetSpecException] 的 500 语义配置错。对齐 unilibs-go/rest query 的
 * ErrKeysetMismatch。
 */
class KeysetMismatchException(message: String = "invalid cursor: sort keys do not match the current sort") :
    RuntimeException(message)

/**
 * keyset 分页的 spec 配置错（空排序、排序 selector 无列映射）——500 语义，
 * 端点接线期即拦。对齐 unilibs-go/rest query 的 ErrBadSpec。
 */
class KeysetSpecException(message: String) : RuntimeException(message)

/**
 * keyset 谓词编译产物：「取下一页」的参数化 WHERE 片段 + 按位对齐的绑定值
 * （gorm 形态 `?` 占位）。
 */
data class KeysetWhere(val where: String, val args: List<Any?>)

/**
 * cursor 分页的 SQL 下半截（标准 §四.5；对齐 unilibs-go/rest query 的
 * KeysetWhere）：姊妹包 pagination 给了游标编解码（[CursorCodec.decode]）与
 * 唯一列守卫（[ensureUniqueSortKey]），但「排序键值 → 下一页 WHERE」的 keyset
 * 谓词编译此前留给消费方手写——这恰是 keyset 分页最容易写错的部分（并列键
 * 逐列展开、降序方向翻转），收进库。
 *
 * 端到端接线形态：
 *
 * ```kotlin
 * val sorts = RsqlSorts.parse(sort, sortable.keys)          // 或端点默认排序
 * ensureUniqueSortKey(sorts.map { it.selector }, "id")
 * val keys = CursorCodec.decode(cursor)                     // 资源侧按键型重定型
 * val kw = Keysets.keysetWhere(sorts, sortable, keys)
 * val where = listOf(kw.where, filterWhere).filter { it.isNotBlank() }
 *     .joinToString(" AND ") { "($it)" }
 * ```
 *
 * 生成元组比较的 OR 展开（数据库可移植——`(a,b) > (?,?)` 行值比较并非全库
 * 支持）：`sort=created_at,-id` → `(created_at > ?) OR (created_at = ? AND id < ?)`。
 * SQL 三值逻辑下列值为 NULL 的行不参与 keyset 匹配——唯一列兜底列应 NOT NULL
 * （[ensureUniqueSortKey] 已要求唯一列，此为接线注意项）。
 */
object Keysets {

    /**
     * 把 cursor 解码出的排序键值编译为「取下一页」的参数化 WHERE。
     * [order] 是生效排序（sort 参数或端点默认排序的 [SortSpec] 序列），
     * [sortable] 是 selector → 列映射，[keys] 与 [order] 一一对应
     * （[CursorCodec.decode] 产物，资源侧已按键型重定型——本件只摆占位，
     * 不关心值类型）。
     *
     * @throws KeysetSpecException 空排序 / 未知 selector（500 语义）
     * @throws KeysetMismatchException 键数不匹配或含 null 键（400 语义）
     */
    @JvmStatic
    fun keysetWhere(order: List<SortSpec>, sortable: Map<String, String>, keys: List<Any?>): KeysetWhere {
        if (order.isEmpty()) {
            throw KeysetSpecException("keyset pagination requires a sort order")
        }
        if (keys.size != order.size) {
            throw KeysetMismatchException()
        }
        val cols = order.map { s ->
            sortable[s.selector] ?: throw KeysetSpecException(
                "sort selector \"${s.selector}\" has no column mapping"
            )
        }
        keys.forEachIndexed { i, k ->
            if (k == null) throw KeysetMismatchException("invalid cursor: sort key ${i + 1} is null")
        }

        val disjuncts = ArrayList<String>(order.size)
        val args = ArrayList<Any?>(keys.size * order.size)
        for (i in order.indices) {
            val op = if (order[i].descending) "<" else ">"
            val parts = ArrayList<String>(i + 1)
            for (j in 0 until i) { // 前序键全等 + 当前键严格比较
                parts += "${cols[j]} = ?"
                args += keys[j]
            }
            parts += "${cols[i]} $op ?"
            args += keys[i]
            disjuncts += "(" + parts.joinToString(" AND ") + ")"
        }
        return KeysetWhere(disjuncts.joinToString(" OR "), args)
    }
}
