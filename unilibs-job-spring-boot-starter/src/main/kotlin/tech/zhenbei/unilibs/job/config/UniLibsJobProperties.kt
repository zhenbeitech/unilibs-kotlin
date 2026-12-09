package tech.zhenbei.unilibs.job.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * `unilibs.job` 前缀配置项：yaml 驱动的任务注册清单
 *
 * 搭配 [JobRegistrationRunner] 在应用启动时幂等注册（存在即先删后建），
 * 让固定调度器可以纯配置接入，无需手写注册代码
 *
 * ```yaml
 * unilibs:
 *   job:
 *     registrations:
 *       - handler-name: wecomSyncJobHandler   # Spring bean 名（即 Quartz JobKey）
 *         param: ""                            # 可空
 *         cron: "0 0 3 * * ?"                  # 触发方式一：cron（6 段 Spring 风格自动归一化）
 *         # interval-ms: 5000                  # 触发方式二：固定间隔（SimpleTrigger repeatForever）
 *         # initial-delay-ms: 8000             #   可选首发延迟
 *         retry-count: 0
 *         retry-interval: 1000
 *         enabled: true                        # false = 确保不在调度器中（存在则删除）
 * ```
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
@ConfigurationProperties("unilibs.job")
class UniLibsJobProperties {

    /** 注册条目清单；空清单 = Runner 空转，不做任何注册动作 */
    var registrations: List<Registration> = emptyList()

    /**
     * 单条注册：`cron` 与 `intervalMs` 恰有其一（都填/都不填启动即抛 [IllegalArgumentException]）
     */
    class Registration {

        /** Spring bean 名，同时是 Quartz JobKey/TriggerKey；对应 bean 须存在且实现 JobHandler */
        var handlerName: String? = null

        /** 任务参数（透传给 JobHandler.execute），可空 */
        var param: String? = null

        /** 触发方式一：CRON 表达式（6 段 Spring 风格或 7 段 Quartz 风格，注册前归一化） */
        var cron: String? = null

        /** 触发方式二：固定触发间隔（毫秒） */
        var intervalMs: Long? = null

        /** interval 触发的首发延迟（毫秒） */
        var initialDelayMs: Long = 0L

        /** 失败重试次数 */
        var retryCount: Int = 0

        /** 重试间隔（毫秒） */
        var retryInterval: Int = 1000

        /** false = 确保该任务不在调度器中（存在则删除），配置即真相、可撤任务 */
        var enabled: Boolean = true
    }
}
