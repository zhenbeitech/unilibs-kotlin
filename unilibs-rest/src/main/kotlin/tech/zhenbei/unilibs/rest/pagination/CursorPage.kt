package tech.zhenbei.unilibs.rest.pagination

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * cursor 模式分页信封（REST 标准 §四.5，可选件、默认不启用；自 unilibs-query
 * 归位 unilibs-rest）：
 * `{ "data": [...], "next_cursor": "…" }`。
 *
 * - 面向移动端无限流、超大/实时变化集合（offset 深翻页漂移、count 昂贵）；
 * - 不承诺 total；
 * - next_cursor 不透明（编码的排序键），客户端禁止解析；`null` = 显式到底；
 *   编解码用 [CursorCodec]（R5 定标配套件）；
 * - 排序键必须含唯一列兜底（R5 升 MUST，见 [ensureUniqueSortKey]）；
 * - limit 钳制与 offset 模式 size 同口径（缺省 20、上限 100、越界钳制不报错），
 *   见 [parseLimit]。
 *
 * wire 字段显式 `@JsonProperty` 自证（`next_cursor` 不依赖宿主全局 SNAKE_CASE
 * 策略——实现矩阵缺口④关闭）。
 */
data class CursorPage<T>(
    @JsonProperty("data")
    val data: List<T> = emptyList(),
    @JsonProperty("next_cursor")
    val nextCursor: String? = null
) {

    companion object {

        /** limit 缺省值（与 offset 模式 size 同口径）。 */
        const val DEFAULT_LIMIT = 20

        /** limit 上限（与 offset 模式 size 同口径）。 */
        const val MAX_LIMIT = 100

        /**
         * 构造 cursor 信封：空 data 恒序列化为 `[]`；nextCursor 为 null 时
         * `"next_cursor":null` 显式到底（不出键省略）。
         */
        fun <T> of(data: List<T>, nextCursor: String?): CursorPage<T> =
            CursorPage(data = data, nextCursor = nextCursor)

        /**
         * 钳制 limit 到合法区间：null 或 <1 → 20；>100 → 100；其余原值。
         */
        fun parseLimit(limit: Int?): Int = when {
            limit == null || limit < 1 -> DEFAULT_LIMIT
            limit > MAX_LIMIT -> MAX_LIMIT
            else -> limit
        }
    }
}
