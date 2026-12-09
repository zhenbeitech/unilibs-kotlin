package tech.zhenbei.unilibs.rest.pagination

/**
 * offset 分页请求参数（REST 标准 §四.4；自 unilibs-query 归位 unilibs-rest；
 * 2026-10-28 自 Java record 逐字转写 Kotlin——钳制语义留在构造期，Java 宿主
 * `new PageQuery(page, size)` 与 Kotlin `PageQuery(page, size)` 同钳）。
 * 列表端点的请求侧约定：1-based page + size。
 *
 * 构造参数在构造期钳制（page<1 → 1，size<1 → 默认，size>100 → 100），故
 * page/size 为构造期派生的只读属性而非 data class 主构造属性（后者无法钳制）。
 *
 * @param page 1-based page number (clamped to >= 1)
 * @param size page size (clamped to 1..100——§四.4 定标上限 100，与 [Pages] 同一口径)
 */
class PageQuery(page: Int, size: Int) {

    val page: Int = if (page < 1) 1 else page

    val size: Int = if (size < 1) DEFAULT_SIZE else minOf(size, MAX_SIZE)

    fun offset(): Long = (page - 1).toLong() * size

    override fun equals(other: Any?): Boolean =
        other is PageQuery && other.page == page && other.size == size

    override fun hashCode(): Int = 31 * page + size

    override fun toString(): String = "PageQuery[page=$page, size=$size]"

    companion object {

        /** size 上限（§四.4：超出钳制到 100，不报错）。 */
        const val MAX_SIZE: Int = 100

        /** size 缺省值。 */
        const val DEFAULT_SIZE: Int = 20

        /**
         * Default first page of 20.
         */
        @JvmStatic
        fun ofDefaults(): PageQuery = PageQuery(1, DEFAULT_SIZE)
    }
}
