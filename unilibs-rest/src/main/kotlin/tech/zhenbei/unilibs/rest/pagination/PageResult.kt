package tech.zhenbei.unilibs.rest.pagination

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 列表唯一分页响应信封（REST 标准 §四.4/§六.2；自 unilibs-query 归位
 * unilibs-rest）。与具体持久化框架无关：`unilibs-jooq-spring-boot-starter`
 * 的分页扩展函数直接返回本类型，依赖方向保持 `业务 → unilibs` 单向。
 *
 * JSON 信封（R5 定标：元数据字段 `current` → `page`，与请求参数同名——
 * 破坏性 wire 变更，消费方同批迁移）：
 * `{ "data": [...], "pagination": { total, size, page, pages } }`。
 * 全部字段显式 `@JsonProperty` 自证 wire 形状，不依赖宿主全局命名策略。
 */
data class PageResult<T>(
    @JsonProperty("data")
    val data: List<T> = emptyList(),
    @JsonProperty("pagination")
    val pagination: Pagination = Pagination()
) {

    data class Pagination(
        @JsonProperty("total")
        val total: Long = 0,
        @JsonProperty("size")
        val size: Long = 10,
        /** 当前页，与请求参数同名（R5 定标：`current` → `page`）。 */
        @JsonProperty("page")
        val page: Long = 1,
        @JsonProperty("pages")
        val pages: Long = 0
    )

    companion object {
        fun <T> of(data: List<T>, total: Long, page: Long, size: Long): PageResult<T> {
            val pages = if (size <= 0) 0 else (total + size - 1) / size
            return PageResult(
                data = data,
                pagination = Pagination(
                    total = total,
                    size = size,
                    page = page,
                    pages = pages
                )
            )
        }
    }
}
