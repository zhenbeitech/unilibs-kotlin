package tech.zhenbei.unilibs.jooq.property

import org.jooq.conf.Settings
import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * jOOQ 起步器配置属性。
 *
 * 集中三类横切关注点的可配置项：
 * 1. `settings` —— 透传给 jOOQ [Settings]，应用可覆盖安全网以外的项；
 *    起步器在装配时强制注入若干安全网设置（见 [tech.zhenbei.unilibs.jooq.config.JooqSettingsConfiguration]）。
 * 2. `audit` —— 审计字段（created_at / updated_at / created_by / updated_by / deleted_at / deleted_by）自动填充。
 * 3. `softDelete` —— 软删除全局 SQL 改写（默认关闭，风险高，开启前应在测试库验证）。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
@ConfigurationProperties(prefix = "unilibs.jooq")
data class JooqProperties(
    /** 透传给 jOOQ 的 Settings；安全网相关字段会被起步器强制覆盖。 */
    var settings: Settings = Settings(),
    /** 审计字段自动填充配置。 */
    var audit: Audit = Audit(),
    /** 软删除配置。 */
    var softDelete: SoftDelete = SoftDelete()
) {
    /**
     * 审计字段自动填充配置。
     *
     * 注意：jOOQ 的 `RecordListener` 仅在 record-based API（`dsl.newRecord(table).store()`）下触发；
     * 对 set-based API（`dsl.insertInto(table).set(field, v).execute()`），需在 repository 中显式调用
     * 扩展函数 [tech.zhenbei.unilibs.jooq.extension.fillAuditForInsert] / [fillAuditForUpdate]。
     *
     * @param enabled 是否启用审计自动填充（默认 true）。
     * @param createdAtColumn 创建时间列名。
     * @param updatedAtColumn 更新时间列名。
     * @param createdByColumn 创建人列名。
     * @param updatedByColumn 更新人列名。
     * @param deletedAtColumn 删除时间列名（软删除场景）。
     * @param deletedByColumn 删除人列名（软删除场景）。
     * @param timestampType 时间戳的 Java 类型，需与表列类型对齐。
     */
    data class Audit(
        var enabled: Boolean = true,
        var createdAtColumn: String = "created_at",
        var updatedAtColumn: String = "updated_at",
        var createdByColumn: String = "created_by",
        var updatedByColumn: String = "updated_by",
        var deletedAtColumn: String = "deleted_at",
        var deletedByColumn: String = "deleted_by",
        var timestampType: TimestampType = TimestampType.OFFSET_DATE_TIME
    )

    /**
     * 软删除全局 SQL 改写配置。
     *
     * 启用后会在 SELECT/UPDATE/DELETE 的 WHERE 子句自动追加 `deleted_at IS NULL`。
     * **默认关闭**：全局 SQL 改写一旦有 bug 会影响所有查询，开启前务必在测试库验证，
     * 并把没有软删除列的表名加入 [excludedTables]。
     *
     * @param enabled 是否启用全局软删除改写（默认 false）。
     * @param columnName 软删除标记列名。
     * @param excludedTables 排除改写的表名（小写，无 schema 前缀）。
     */
    data class SoftDelete(
        var enabled: Boolean = false,
        var columnName: String = "deleted_at",
        var excludedTables: List<String> = emptyList()
    )

    /**
     * 审计时间戳的 Java 类型枚举。
     *
     * 对齐宿主服务现状：多数表用 [OFFSET_DATE_TIME]，少数历史表用 [LOCAL_DATE_TIME]。
     * 起步器只做单表查询无法同时支持两种类型；当前 listener 默认按 [OFFSET_DATE_TIME] 填值，
     * 若表列为 `TIMESTAMP` 类型，仍可由 jOOQ 的类型转换兼容。
     */
    enum class TimestampType {
        OFFSET_DATE_TIME,
        LOCAL_DATE_TIME,
        INSTANT
    }
}
