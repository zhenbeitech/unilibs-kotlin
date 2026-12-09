package tech.zhenbei.unilibs.mybatis.domain

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import java.io.Serializable

/**
 * PageParam 分页参数
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
open class PageParam(
    /**
     * 页码，从 1 开始
     */
    @field:NotNull(message = "页码不能为空")
    @field:Min(value = 1, message = "页码最小值为 1")
    open var pageNo: Int = PAGE_NO,

    /**
     * 每页条数，最大值为 100
     */
    @field:NotNull(message = "每页条数不能为空")
    @field:Min(value = 1, message = "每页条数最小值为 1")
    @field:Max(value = 100, message = "每页条数最大值为 100")
    open var pageSize: Int = PAGE_SIZE
) : Serializable {

    companion object {
        @Min(value = 0L, message = "页码不能小于 0")
        private const val PAGE_NO = 1

        @Min(value = 0L, message = "分页大小不能小于 0")
        private const val PAGE_SIZE = 10

        /**
         * 每页条数 - 不分页
         * 例如说，导出接口，可以设置 pageSize 为 -1 不分页，查询所有数据。
         */
        const val PAGE_SIZE_NONE = -1
    }
}
