package tech.zhenbei.unilibs.rest.query

/**
 * 列表端点 sort 参数编译产物（REST 标准 §四.6）：selector 白名单内字段 + 方向。
 * 服务层将其映射为 Comparator / ORDER BY；空列表 = 端点默认排序。
 *
 * @JvmRecord 保 Java 宿主 record 风格访问器（`spec.selector()`），Kotlin 侧属性
 * 访问（`spec.selector`）——2026-10-28 自 Java record 逐字转写。
 */
@JvmRecord
data class SortSpec(val selector: String, val descending: Boolean)
