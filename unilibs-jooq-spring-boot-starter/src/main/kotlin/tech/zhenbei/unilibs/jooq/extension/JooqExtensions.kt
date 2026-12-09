package tech.zhenbei.unilibs.jooq.extension

import org.jooq.Condition
import org.jooq.Field
import org.jooq.Record
import org.jooq.impl.DSL
import tech.zhenbei.unilibs.jooq.property.JooqProperties
import java.sql.Timestamp
import java.time.OffsetDateTime

/**
 * jOOQ 通用扩展函数集合。
 *
 * 集中各宿主服务 repository 各自复制粘贴的工具，
 * 消除 ~19 处手写 `deleted_at IS NULL` 与 ~23 处时间类型转换器。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */

// ---------------------------------------------------------------------------
// 软删除条件
// ---------------------------------------------------------------------------

/**
 * 返回 `<deletedAtColName> IS NULL` 条件，用于过滤未软删行。
 *
 * 用法（替代手写 `.and(deletedAtField.isNull)`）：
 * ```kotlin
 * dsl.select(*allFields).from(table)
 *     .where(uuidField.eq(uuid)).and(DSL.notDeleted())
 *     .limit(1).fetchOne(::mapToEntity)
 * ```
 *
 * 注意：若已启用 [tech.zhenbei.unilibs.jooq.listener.SoftDeleteVisitListener] 全局改写，
 * 调用本函数会造成重复 AND 条件（功能正确但冗余），二选一即可。
 */
fun notDeleted(deletedAtColName: String = "deleted_at"): Condition =
    DSL.field(DSL.name(deletedAtColName)).isNull

/**
 * 基于已有字段返回未软删条件（当 repository 已持有 deletedAt 字段引用时更直接）。
 */
fun Field<*>.notDeleted(): Condition = this.isNull

// ---------------------------------------------------------------------------
// 双 ID 解析（snowflake Long 内部 id + UUIDv7 String 公开 id）
// ---------------------------------------------------------------------------

/**
 * 双 ID 解析入口：若字符串可解析为 Long，则视作内部 id；否则视作 UUID。
 *
 * 对齐宿主服务端 credential repository 常见的判定逻辑（数值=id，非数值=uuid）。
 */
fun String?.asIdOrNull(): Long? = this?.toLongOrNull()

// ---------------------------------------------------------------------------
// 时间类型转换（OffsetDateTime <-> Timestamp）
// ---------------------------------------------------------------------------

/** `OffsetDateTime?` -> `Timestamp?`，落库用。对齐 uiam 多数 repo 的 `toTimestamp()` 私有方法。 */
fun OffsetDateTime?.toTimestamp(): Timestamp? = this?.let { Timestamp.from(it.toInstant()) }

/** `Timestamp?` -> `OffsetDateTime?`，读库用。对齐 uiam 多数 repo 的 `toOffsetDateTime()` 私有方法。 */
fun Timestamp?.toOffsetDateTime(): OffsetDateTime? =
    this?.let { OffsetDateTime.ofInstant(it.toInstant(), OffsetDateTime.now().offset) }

// ---------------------------------------------------------------------------
// set-based API 的审计填充（绕过 RecordListener 仅对 record API 生效的限制）
// ---------------------------------------------------------------------------

/**
 * 在 insert 前填充审计时间戳与 `*_by`（set-based API 手动调用）。
 *
 * 用于 `dsl.insertInto(table).set(field, v)` 场景下显式填充审计字段，
 * 替代每个 repository 复制粘贴的 `prepareForInsert()` 私有方法。
 *
 * 仅当 record 中实际存在对应字段时才写入。
 *
 * @return 当前 record，便于链式调用。
 */
fun Record.fillAuditForInsert(props: JooqProperties, userId: Long? = null): Record {
    if (!props.audit.enabled) return this
    val audit = props.audit
    val now = OffsetDateTime.now()
    setFieldIfPresent(audit.createdAtColumn, now)
    setFieldIfPresent(audit.updatedAtColumn, now)
    val uid = userId
    if (uid != null) {
        setFieldIfPresent(audit.createdByColumn, uid)
        setFieldIfPresent(audit.updatedByColumn, uid)
    }
    return this
}

/**
 * 在 update 前填充审计时间戳与 `updated_by`（set-based API 手动调用）。
 *
 * @return 当前 record，便于链式调用。
 */
fun Record.fillAuditForUpdate(props: JooqProperties, userId: Long? = null): Record {
    if (!props.audit.enabled) return this
    val audit = props.audit
    setFieldIfPresent(audit.updatedAtColumn, OffsetDateTime.now())
    if (userId != null) {
        setFieldIfPresent(audit.updatedByColumn, userId)
    }
    return this
}

/** 仅当 record 实际存在该字段（按列名）时才写入值。 */
private fun Record.setFieldIfPresent(columnName: String, value: Any) {
    val field = runCatching { this.field(columnName) }.getOrNull() ?: return
    @Suppress("UNCHECKED_CAST")
    this[field as Field<Any?>] = value
}
