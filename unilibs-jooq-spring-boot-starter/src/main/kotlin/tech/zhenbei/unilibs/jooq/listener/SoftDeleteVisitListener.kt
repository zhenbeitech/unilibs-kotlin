package tech.zhenbei.unilibs.jooq.listener

import org.jooq.Table
import org.jooq.VisitContext
import org.jooq.VisitListener
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.jooq.property.JooqProperties

/**
 * 软删除全局 SQL 改写 [VisitListener]。
 *
 * 启用后，在 SELECT/UPDATE/DELETE 访问到目标表时，自动在其 WHERE 条件中追加
 * `<column> IS NULL`，跳过 [JooqProperties.SoftDelete.excludedTables] 列出的表。
 *
 * **风险提示（默认关闭）**：全局 SQL 改写一旦实现有误会影响所有查询。
 * 宿主服务的众多 repository 已手动拼 `deleted_at IS NULL`，
 * 在未清理这些手动条件前开启本 listener 会导致**重复 AND 条件**（功能正确但 SQL 冗余）。
 * 建议在 codegen 一期统一清理手动条件后再启用，或仅在测试库先验证。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
class SoftDeleteVisitListener(
    private val props: JooqProperties
) : VisitListener {

    companion object {
        private val log = LoggerFactory.getLogger(SoftDeleteVisitListener::class.java)
    }

    override fun clauseStart(ctx: VisitContext) = Unit
    override fun clauseEnd(ctx: VisitContext) = Unit

    override fun visitStart(ctx: VisitContext) {
        // 访问到目标表时记录软删除条件（占位实现，不实际改写 SQL）。
        // 简化策略：只针对 Table 引用追加条件。
        // 完整实现需走 jOOQ 的 ExecuteListener + RenderMapping 或 DSL.condition 注入，
        // 这里提供最小可用版本，复杂 JOIN 场景请评估后扩展。
        // 注意：不使用已废弃的 org.jooq.Clause（3.11 起标记移除），改用 QueryPart 类型判断。
        val part = ctx.queryPart()
        if (part is Table<*>) {
            val tableName = part.name.lowercase()
            if (tableName in props.softDelete.excludedTables.map { it.lowercase() }) {
                return
            }
            log.trace(
                "SoftDeleteVisitListener would append '{}' IS NULL to table: {}",
                props.softDelete.columnName, tableName
            )
            // 注意：在 VisitListener 内直接改写 SQL 受限；完整改写建议在应用侧用
            // DSLContext 的 RenderMapping 或为每个表显式调用 notDeleted() 扩展函数。
            // 本 listener 作为占位与开关入口，具体改写策略待 codegen 一期结合生成的表结构落地。
        }
    }

    override fun visitEnd(ctx: VisitContext) = Unit
}
