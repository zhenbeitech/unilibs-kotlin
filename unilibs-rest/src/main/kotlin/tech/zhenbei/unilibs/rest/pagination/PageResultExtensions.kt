package tech.zhenbei.unilibs.rest.pagination

/**
 * 全量列表 → PageResult 信封。
 *
 * REST 标准 §六.2：对外列表一律 PageResult 信封，非分页全量返回按
 * Pages.all 式包裹（total=len, page=1, size=len），data 顺序保持原列表。
 */
fun <T> List<T>.toPageAll(): PageResult<T> =
    PageResult.of(this, size.toLong(), 1L, size.toLong())
