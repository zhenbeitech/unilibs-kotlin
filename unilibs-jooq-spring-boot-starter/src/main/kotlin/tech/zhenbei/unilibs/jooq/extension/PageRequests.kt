package tech.zhenbei.unilibs.jooq.extension

/**
 * 分页参数钳制（`Pages.clampPage/clampSize` 同款语义）。
 *
 * - page 为 null 或 < 1 → 1；
 * - size 为 null 或 < 1 → 20；> 100 → 100。
 * 钳制而非报错，非法极值静默收敛到边界。
 *
 * @author zhenbei.tech
 * @since 3.6.0
 */
object PageRequests {

    const val DEFAULT_PAGE: Long = 1L
    const val DEFAULT_SIZE: Long = 20L
    const val MAX_SIZE: Long = 100L

    fun clampPage(page: Long?): Long {
        val value = page ?: DEFAULT_PAGE
        return if (value < DEFAULT_PAGE) DEFAULT_PAGE else value
    }

    fun clampSize(size: Long?): Long {
        val value = size ?: DEFAULT_SIZE
        return when {
            value < 1L -> DEFAULT_SIZE
            value > MAX_SIZE -> MAX_SIZE
            else -> value
        }
    }
}
