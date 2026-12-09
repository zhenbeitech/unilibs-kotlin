package tech.zhenbei.unilibs.rest.pagination

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 计数信封（REST 标准 §六.3）：`{ "count": N }` 对象信封。
 *
 * 用于 count 型端点（计数场景不套 PageResult）。本类只造协议件，
 * 端点是否启用由消费方决定；门面见 [Pages.count]。
 */
data class CountResult(
    @JsonProperty("count")
    val count: Long
)
