package tech.zhenbei.unilibs.mybatis.domain

import java.io.Serializable

/**
 * 排序字段 DTO
 * 
 * 类名加了 ing 的原因是，避免和 ES SortField 重名。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class SortingField(
    /**
     * 字段
     */
    var field: String = "",

    /**
     * 顺序
     */
    var order: String = ORDER_ASC
) : Serializable {

    companion object {
        /**
         * 顺序 - 升序
         */
        const val ORDER_ASC = "asc"

        /**
         * 顺序 - 降序
         */
        const val ORDER_DESC = "desc"
    }
}
