package tech.zhenbei.unilibs.mybatis.domain

/**
 * 可排序的分页参数
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class SortablePageParam(
    pageNo: Int = 1,
    pageSize: Int = 10,
    /**
     * 排序字段
     */
    var sortingFields: List<SortingField>? = null
) : PageParam(pageNo, pageSize)