package tech.zhenbei.unilibs.jooq.spi

/**
 * 审计字段中 `created_by` / `updated_by` / `deleted_by` 的当前用户ID来源 SPI。
 *
 * 起步器保持依赖方向单向（app → unilibs），**不直接依赖** app 侧的请求上下文
 * （如应用侧的安全/请求上下文）。
 * 应用侧需提供一个实现本接口的 Bean，内部读取自己的安全/请求上下文返回当前用户ID。
 *
 * 当上下文中无可用用户（如系统任务、定时回填）时返回 `null`；
 * 此时审计 listener 只填充时间戳，不写入 `*_by` 列。
 *
 * 示例实现（应用侧）：
 * ```kotlin
 * @Component
 * class UiJooqAuditUserProvider : JooqAuditUserProvider {
 *     override fun currentUserId(): Long? = RequestContext.getUserId()
 * }
 * ```
 *
 * @author zhenbei.tech
 * @since 2026-07-03
 */
interface JooqAuditUserProvider {
    /**
     * 返回当前操作用户ID，无上下文时返回 `null`。
     * 实现应保证线程安全且无副作用（在 jOOQ 执行链路中被调用）。
     */
    fun currentUserId(): Long?
}
