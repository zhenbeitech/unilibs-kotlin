package tech.zhenbei.unilibs.rest.query

/**
 * sort 参数解析（REST 标准 §四.6）：`sort=created_at,-name`，逗号分隔多字段，
 * `-` 前缀降序；selector 白名单，未知 → IllegalArgumentException（调用方转 400）；
 * null/blank → 空列表（端点默认排序由调用方补齐）。
 *
 * 2026-10-28 自 Java 逐字转写，@JvmStatic 保 Java 宿主静态调用形态。
 */
object RsqlSorts {

    @JvmStatic
    fun parse(sort: String?, whitelist: Set<String>): List<SortSpec> {
        if (sort == null || sort.isBlank()) {
            return emptyList()
        }
        val specs = ArrayList<SortSpec>()
        // Kotlin split 天然保留尾部空段（Java split 默认丢弃须 -1 才保留），
        // `name,,` 的空段须按 blank 段拒绝
        for (token in sort.split(",")) {
            val trimmed = token.trim()
            if (trimmed.isEmpty()) {
                throw IllegalArgumentException("sort field must not be blank")
            }
            val descending = trimmed.startsWith("-")
            val name = if (descending) trimmed.substring(1) else trimmed
            if (!whitelist.contains(name)) {
                throw IllegalArgumentException("Unknown sort field: $name")
            }
            specs.add(SortSpec(name, descending))
        }
        return specs.toList()
    }
}
