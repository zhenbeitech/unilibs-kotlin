package tech.zhenbei.unilibs.jooq.support

import org.jooq.Table

/**
 * 标记接口：声明一个 jOOQ [Table] 含审计列（created_at / updated_at 等）。
 *
 * [tech.zhenbei.unilibs.jooq.listener.AuditRecordListener] 仅对实现本接口的表
 * 对应的 record 生效，避免给没有审计列的表填充审计值导致 SQL 报错。
 *
 * 用法：
 * - 开启 codegen 后，让生成的表类实现本接口（通过 codegen 的 `implements` 配置或手动继承）。
 * - 未使用 codegen 的现状下，可在 repository 中用包装扩展函数判定，
 *   或对 set-based 写法改用 [tech.zhenbei.unilibs.jooq.extension.fillAuditForInsert] 手动填充。
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
interface AuditAwareTable<R : org.jooq.Record> : Table<R>
