package tech.zhenbei.unilibs.job.config

import org.quartz.CronExpression
import org.quartz.JobKey
import org.quartz.Scheduler
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.ApplicationContext
import tech.zhenbei.unilibs.job.core.SchedulerManager
import tech.zhenbei.unilibs.job.core.handler.JobHandler

/**
 * 配置驱动的幂等任务注册 Runner（消费 [UniLibsJobProperties]）
 *
 * 语义（spec §2.4）：
 * - 条目校验 fail-fast：`cron` 与 `interval-ms` 恰有其一；cron 先经 [SchedulerManager.normalizeCron]
 *   归一化再 `CronExpression.isValidExpression` 预检（Quartz `cronSchedule` 对非法表达式抛的是
 *   RuntimeException，消息不带条目定位，故 Runner 自做预检、抛 IAE 带条目名）；interval-ms ≤ 0 拒绝
 * - handler bean 存在性：`containsBean(handlerName)` 且类型为 [JobHandler]；缺失
 *   （能力开关裁剪/拼写错）WARN 跳过不炸启动——下游调度器带 @ConditionalOnProperty 裁剪是合法形态
 * - 幂等：`scheduler.checkExists(JobKey)` → 存在则先 `deleteJob` 再重新注册（简单替换，
 *   不走 updateJob；代价是丢失 pause 状态，v1 接受）
 * - `enabled=false` → `checkExists` 则 `deleteJob`（配置即真相，可撤任务）
 *
 * 注册摘要日志：成功 N / 撤销 M / 跳过 K（含原因）
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
class JobRegistrationRunner(
    private val properties: UniLibsJobProperties,
    private val schedulerManager: SchedulerManager,
    private val scheduler: Scheduler?,
    private val applicationContext: ApplicationContext
) : ApplicationRunner {

    companion object {
        private val log = LoggerFactory.getLogger(JobRegistrationRunner::class.java)
    }

    override fun run(args: ApplicationArguments) {
        val registrations = properties.registrations
        if (registrations.isEmpty()) {
            // 空清单 = 未启用配置注册，保持零日志零副作用
            return
        }

        if (scheduler == null) {
            log.warn(
                "[unilibs-job 配置注册] Quartz Scheduler 未装配（spring.quartz 被排除？），跳过 {} 条注册",
                registrations.size
            )
            return
        }

        var registered = 0
        var removed = 0
        val skipped = mutableListOf<String>()

        registrations.forEachIndexed { index, registration ->
            val label = "unilibs.job.registrations[$index](handlerName=${registration.handlerName})"

            // 条目校验（fail-fast，异常带条目名）
            validateRegistration(index, registration, label)

            val handlerName = registration.handlerName!!

            // enabled=false：配置即真相——存在则撤销，不存在则无事可做
            if (!registration.enabled) {
                if (scheduler.checkExists(JobKey(handlerName))) {
                    schedulerManager.deleteJob(handlerName)
                    removed++
                    log.info("[unilibs-job 配置注册] 条目 {} 已停用（enabled=false），撤销既有任务", label)
                } else {
                    log.info("[unilibs-job 配置注册] 条目 {} 已停用（enabled=false），调度器无既有任务", label)
                }
                return@forEachIndexed
            }

            // handler bean 缺失或类型不对 → WARN 跳过（不炸启动）
            if (!handlerBeanPresent(handlerName)) {
                skipped.add("$label: handler bean 缺失或类型不是 JobHandler")
                log.warn("[unilibs-job 配置注册] 条目 {} 的 handler bean 缺失或类型不是 JobHandler，跳过注册", label)
                return@forEachIndexed
            }

            // 幂等：存在即先删后建（丢 pause 状态，v1 接受）
            if (scheduler.checkExists(JobKey(handlerName))) {
                schedulerManager.deleteJob(handlerName)
            }

            // jobId 仅日志/留痕用：取条目在清单中的序号（0 起）
            if (registration.cron != null) {
                schedulerManager.addJob(
                    index.toLong(),
                    handlerName,
                    registration.param,
                    registration.cron!!,
                    registration.retryCount,
                    registration.retryInterval
                )
                log.info(
                    "[unilibs-job 配置注册] 条目 {} 注册成功（cron={} retryCount={} retryInterval={}ms）",
                    label, registration.cron, registration.retryCount, registration.retryInterval
                )
            } else {
                schedulerManager.addIntervalJob(
                    index.toLong(),
                    handlerName,
                    registration.param,
                    registration.intervalMs!!,
                    registration.initialDelayMs,
                    registration.retryCount,
                    registration.retryInterval
                )
                log.info(
                    "[unilibs-job 配置注册] 条目 {} 注册成功（intervalMs={}ms initialDelayMs={}ms retryCount={} retryInterval={}ms）",
                    label, registration.intervalMs, registration.initialDelayMs,
                    registration.retryCount, registration.retryInterval
                )
            }
            registered++
        }

        log.info(
            "[unilibs-job 配置注册] 完成：成功 {} / 撤销 {} / 跳过 {}（共 {} 条）",
            registered, removed, skipped.size, registrations.size
        )
        skipped.forEach { log.warn("[unilibs-job 配置注册] 跳过明细：{}", it) }
    }

    /**
     * 条目校验（fail-fast）：cron 与 interval-ms 恰有其一、cron 归一化后过 Quartz 预检、interval-ms 为正
     */
    private fun validateRegistration(index: Int, registration: UniLibsJobProperties.Registration, label: String) {
        if (registration.handlerName.isNullOrBlank()) {
            throw IllegalArgumentException("unilibs.job.registrations[$index] 缺少 handler-name")
        }

        val cron = registration.cron
        val intervalMs = registration.intervalMs

        when {
            cron != null && intervalMs != null ->
                throw IllegalArgumentException(
                    "条目 $label 配置错误：cron 与 interval-ms 恰有其一，两者都配置了（cron=$cron, intervalMs=$intervalMs）"
                )

            cron == null && intervalMs == null ->
                throw IllegalArgumentException(
                    "条目 $label 配置错误：cron 与 interval-ms 恰有其一，两者都未配置"
                )

            cron != null -> {
                // 先归一化（段数错在归一化就拦下），再过 Quartz 语法预检
                val normalized = try {
                    SchedulerManager.normalizeCron(cron)
                } catch (e: IllegalArgumentException) {
                    throw IllegalArgumentException("条目 $label 的 cron 非法：$cron（${e.message}）", e)
                }
                if (!CronExpression.isValidExpression(normalized)) {
                    throw IllegalArgumentException(
                        "条目 $label 的 cron 非法：$cron（归一化后 $normalized 未通过 Quartz 校验）"
                    )
                }
            }

            else -> {
                val interval = intervalMs
                if (interval == null || interval <= 0L) {
                    throw IllegalArgumentException("条目 $label 的 interval-ms 须为正数，实际 $interval")
                }
            }
        }
    }

    /**
     * handler bean 存在性：bean 名存在且类型可赋值给 [JobHandler]
     * （getType 对代理 bean 返回代理类，JDK 代理/CGLIB 子类均实现该接口，判定不受影响）
     */
    private fun handlerBeanPresent(handlerName: String): Boolean {
        if (!applicationContext.containsBean(handlerName)) {
            return false
        }
        val type = applicationContext.getType(handlerName) ?: return false
        return JobHandler::class.java.isAssignableFrom(type)
    }
}
