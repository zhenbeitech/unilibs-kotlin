package tech.zhenbei.unilibs.jooq.extension

import org.jooq.*
import tech.zhenbei.unilibs.rest.pagination.PageResult

/**
 * jOOQ 单表分页扩展函数。
 *
 * 收口各宿主服务 repository 复制粘贴的分页样板：count 查询 + LIMIT/OFFSET 算术 +
 * `PageResult` 装配。调用方只需提供 4 个真正逐方法变化的输入：
 * [table]、[fields]、[condition]、[orderBy] 与行映射器 [mapper]。
 *
 * 内置能力（替代各 repo 手写）：
 * - `pageSize <= 0` 守卫：返回空数据 + 正确 total，不扫描全表（修掉 ConnectorConfigService 漏掉的 bug）。
 * - offset 算术 `((pageNum - 1).coerceAtLeast(0) * pageSize)`（消除 10+ 处复制）。
 * - count 查询 `fetchCount(selectOne().from(table).where(condition))`（jOOQ 自动剥 ORDER BY）。
 *
 * 设计说明：
 * - 用 [Collection]<[SortField]<*>> 支持多字段排序，列表顺序即 ORDER BY 优先级，为将来对齐 MyBatis `SortablePageParam` 预留。
 * - jOOQ 的 `fetchCount` 与 `limit/offset` 都是跨方言 API，MySQL / PostgreSQL 行为一致。
 * - 不提供 `pageSize = -1` 取全量的 sentinel：jOOQ 现状无人用此模式（YAGNI）；如需可后续加重载。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */

/**
 * 分页查询（vararg 字段 + 多字段排序）。
 *
 * 字段用 `vararg` 而非 `Array<Field<*>>`，避免 Kotlin 数组不变性导致
 * `Array<Field<Long>>` 无法传入 `Array<Field<*>>` 形参。调用方照常用展开运算符：
 * `dsl.pageSelect(TABLE, *ALL_FIELDS, ...)`，或省略展开直接传单字段。
 *
 * @param table 目标表。
 * @param fields 查询字段（vararg，对应 repo 现状的 `*ALL_FIELDS`）。
 * @param condition WHERE 条件（调用方在 service/repository 层组装好）。
 * @param orderBy 排序字段集合，列表顺序即 ORDER BY 优先级；空集合表示不排序。
 * @param pageNum 页码，从 1 开始。
 * @param pageSize 每页条数；`<= 0` 时返回空数据 + 正确 total。
 * @param mapper 行 -> 实体/DTO 映射（对应 repo 的 `::mapXxx`）。
 * @return [PageResult]，含当前页数据 + 分页元信息。
 */
fun <T> DSLContext.pageSelect(
    table: Table<*>,
    condition: Condition,
    orderBy: Collection<SortField<*>>,
    pageNum: Long,
    pageSize: Long,
    mapper: (Record) -> T,
    vararg fields: Field<*>
): PageResult<T> {
    val total = fetchCount(selectOne().from(table).where(condition)).toLong()
    if (pageSize <= 0L) {
        return PageResult.of(emptyList(), total, pageNum, pageSize)
    }

    val records = select(fields.toList())
        .from(table)
        .where(condition)
        .apply { if (orderBy.isNotEmpty()) orderBy(orderBy) }
        .limit(pageSize.toInt())
        .offset(((pageNum - 1).coerceAtLeast(0) * pageSize).toInt())
        .fetch(mapper)

    return PageResult.of(records, total, pageNum, pageSize)
}

/**
 * 便捷重载：单排序字段。
 *
 * 匹配宿主服务的普遍现状——大多数 repo 用单一 `CREATED_AT.desc()`。
 */
fun <T> DSLContext.pageSelect(
    table: Table<*>,
    condition: Condition,
    orderBy: SortField<*>,
    pageNum: Long,
    pageSize: Long,
    mapper: (Record) -> T,
    vararg fields: Field<*>
): PageResult<T> = pageSelect(table, condition, listOf(orderBy), pageNum, pageSize, mapper, *fields)
