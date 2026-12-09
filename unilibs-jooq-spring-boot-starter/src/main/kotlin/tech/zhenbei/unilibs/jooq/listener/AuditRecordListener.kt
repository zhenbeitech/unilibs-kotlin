package tech.zhenbei.unilibs.jooq.listener

import org.jooq.Field
import org.jooq.Record
import org.jooq.RecordContext
import org.jooq.RecordListener
import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.jooq.property.JooqProperties
import tech.zhenbei.unilibs.jooq.property.JooqProperties.TimestampType
import tech.zhenbei.unilibs.jooq.spi.JooqAuditUserProvider
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime

/**
 * jOOQ [RecordListener]：在 record-based API（`record.store()` / `record.update()` / `record.delete()`）下
 * 自动填充审计字段（时间戳 + `*_by`）。
 *
 * **重要**：本 listener **仅对 record-based API 生效**。对大量使用的
 * set-based API（`dsl.insertInto(t).set(field, v).execute()`），jOOQ 不会触发 `RecordListener`，
 * 需在 repository 中显式调用扩展函数
 * [tech.zhenbei.unilibs.jooq.extension.fillAuditForInsert] / [fillAuditForUpdate]。
 *
 * 判定是否填审计字段的方式：检查 record 是否实际含对应列名（[Record.field]）。
 * 这样在未启用 codegen、尚未让生成的表实现 [tech.zhenbei.unilibs.jooq.support.AuditAwareTable]
 * 标记接口的当下也能工作；[AuditAwareTable] 留作 codegen 后的更精确开关。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
class AuditRecordListener(
    private val props: JooqProperties,
    private val userProvider: JooqAuditUserProvider?
) : RecordListener {

    companion object {
        private val log = LoggerFactory.getLogger(AuditRecordListener::class.java)
    }

    override fun insertStart(ctx: RecordContext) {
        val record = ctx.record()
        val audit = props.audit
        val now = currentTimestamp()
        val userId = userProvider?.currentUserId()

        setIfFieldPresent(record, audit.createdAtColumn, now)
        setIfFieldPresent(record, audit.updatedAtColumn, now)
        if (userId != null) {
            setIfFieldPresent(record, audit.createdByColumn, userId)
            setIfFieldPresent(record, audit.updatedByColumn, userId)
        }
    }

    override fun updateStart(ctx: RecordContext) {
        val record = ctx.record()
        val audit = props.audit
        val now = currentTimestamp()
        val userId = userProvider?.currentUserId()

        setIfFieldPresent(record, audit.updatedAtColumn, now)
        if (userId != null) {
            setIfFieldPresent(record, audit.updatedByColumn, userId)
        }
    }

    override fun deleteStart(ctx: RecordContext) {
        // 软删除场景：record.delete() 走真实 DELETE 时无法填 deleted_*，
        // 软删除通常实现为 update set deleted_at；此处留空，软删除由 set-based 路径或
        // SoftDeleteVisitListener 处理。如需在 record.delete() 时改为软删，应用可覆盖本方法。
    }

    // record.store()/update()/delete() 成功后的回调，本起步器无需处理
    override fun insertEnd(ctx: RecordContext) = Unit
    override fun updateEnd(ctx: RecordContext) = Unit
    override fun deleteEnd(ctx: RecordContext) = Unit

    // ---- internals ----

    /**
     * 仅当 record 中实际存在该字段（按列名）时才赋值，避免对无审计列的表写入导致 SQL 错误。
     * [Record.field] 找不到列名时会抛 [IllegalArgumentException]，这里吞掉返回。
     */
    private fun setIfFieldPresent(record: Record, columnName: String, value: Any) {
        val field = runCatching { record.field(columnName) }.getOrNull() ?: return
        @Suppress("UNCHECKED_CAST")
        record[field as Field<Any?>] = value
    }

    /**
     * 按 [JooqProperties.Audit.timestampType] 生成当前时间戳值。
     */
    private fun currentTimestamp(): Any = when (props.audit.timestampType) {
        TimestampType.OFFSET_DATE_TIME -> OffsetDateTime.now()
        TimestampType.LOCAL_DATE_TIME -> LocalDateTime.now()
        TimestampType.INSTANT ->
            // 多数 JDBC 驱动不直接接受 Instant，落库前转 Timestamp
            Timestamp.from(Instant.now())
    }
}
