package tech.zhenbei.unilibs.rest.pagination

/**
 * 把 [PageResult] 的数据行按 [transform] 映射为新类型，分页元信息
 * （total/size/page/pages）原样保留。
 *
 * 用于 controller/service 把实体型分页结果转成 DTO 型，替代手写
 * `PageResult.of(page.data.map { ... }, page.pagination.total, ...)` 的重复装配。
 */
fun <T, R> PageResult<T>.map(transform: (T) -> R): PageResult<R> {
    return PageResult(
        data = data.map(transform),
        pagination = pagination
    )
}
