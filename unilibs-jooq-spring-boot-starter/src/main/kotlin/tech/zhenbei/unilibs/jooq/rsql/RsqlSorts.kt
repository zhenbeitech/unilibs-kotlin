package tech.zhenbei.unilibs.jooq.rsql

import org.jooq.Field
import org.jooq.SortField

/**
 * 排序参数解析（标准语法：`sort=created_at,-name`）。
 *
 * - 逗号分隔多字段，列表顺序即 ORDER BY 优先级；
 * - `-` 前缀 = desc，无前缀 = asc；
 * - 字段必须命中白名单，产物为类型安全的 jOOQ [SortField]，不拼接 SQL 文本；
 * - null / blank → 空列表（默认排序由调用方补齐）。
 */
fun rsqlSortFields(sort: String?, whitelist: Map<String, Field<*>>): List<SortField<*>> {
    if (sort.isNullOrBlank()) return emptyList()
    return sort.split(",").map { token ->
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("sort field must not be blank")
        }
        val descending = trimmed.startsWith("-")
        val name = if (descending) trimmed.substring(1) else trimmed
        val field = whitelist[name] ?: throw IllegalArgumentException("Unknown sort field: $name")
        if (descending) field.desc() else field.asc()
    }
}
