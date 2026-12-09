package tech.zhenbei.unilibs.rest.pagination

/**
 * 分页信封构造与参数钳制工具（自 unilibs-query 归位 unilibs-rest；2026-10-28 自 Java
 * 逐字转写 Kotlin，@JvmStatic 保 Java 宿主 `Pages.of(...)` 静态调用形态）。对外响应
 * 统一使用本模块类型 [PageResult]
 * （JSON：`{data, pagination{total,size,page,pages}}`——R5 定标 current → page）。
 *
 * 配套 query 参数：`page`（1-based）+ `size`；`size` 上限 100
 * （§四.4：超出钳制不报错）。游标模式（limit/cursor）不使用本信封——cursor 协议件
 * 见共享类型 `CursorPage`（§四.5，可选件）；计数端点走 [count]（§六.3）。
 */
object Pages {

    const val DEFAULT_PAGE: Int = 1

    const val DEFAULT_SIZE: Int = 20

    const val MAX_SIZE: Int = 100

    @JvmStatic
    fun <T> of(data: List<T>, total: Long, page: Long, size: Long): PageResult<T> =
        PageResult.of(data, total, page, size)

    @JvmStatic
    fun <T> empty(page: Long, size: Long): PageResult<T> =
        PageResult.of(emptyList(), 0, page, size)

    /**
     * 字典/父资源子列表等不分页集合的信封包裹：data 即固定大小的 page
     * （page=1、size=total=全量），读取方统一走 data，不再区分 List/Page 两种形态。
     */
    @JvmStatic
    fun <T> all(data: List<T>): PageResult<T> =
        PageResult.of(data, data.size.toLong(), DEFAULT_PAGE.toLong(), data.size.toLong())

    /**
     * 计数信封（REST 标准 §六.3）：`{"count": N}`。count 型端点不套 PageResult。
     */
    @JvmStatic
    fun count(total: Long): CountResult = CountResult(total)

    /**
     * 内存切片分页（全量取回后切片，适合配置集/聚合查询等量级可控场景）。
     */
    @JvmStatic
    fun <T> slice(data: List<T>, page: Int?, size: Int?): PageResult<T> {
        val p = clampPage(page)
        val sz = clampSize(size)
        val from = minOf((p - 1) * sz, data.size)
        val to = minOf(from + sz, data.size)
        return PageResult.of(data.subList(from, to), data.size.toLong(), p.toLong(), sz.toLong())
    }

    /**
     * 钳制分页参数到合法区间（page<1 → 1，size<1 → 默认，size>100 → 100）。
     */
    @JvmStatic
    fun clampPage(page: Int?): Int = if (page == null || page < 1) DEFAULT_PAGE else page

    @JvmStatic
    fun clampSize(size: Int?): Int {
        if (size == null || size < 1) {
            return DEFAULT_SIZE
        }

        return minOf(size, MAX_SIZE)
    }
}
