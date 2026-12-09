package tech.zhenbei.unilibs.job.core

import org.quartz.*
import tech.zhenbei.unilibs.job.core.enums.JobDataKeyEnum
import tech.zhenbei.unilibs.job.core.handler.JobHandlerInvoker
import java.time.Instant
import java.util.*

/**
 * [Scheduler] 的管理器，负责创建任务
 *
 * 考虑到实现的简洁性，我们使用 jobHandlerName 作为唯一标识，即：
 * 1. Job 的 [JobDetail.getKey]
 * 2. Trigger 的 [Trigger.getKey]
 *
 * 另外，jobHandlerName 对应到 Spring Bean 的名字，直接调用
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class SchedulerManager(private val scheduler: Scheduler?) {

    companion object {

        /** 6/7 段 cron 中 day-of-month 的段下标（秒 分 时 日 月 周 [年]） */
        private const val DAY_OF_MONTH_INDEX = 3

        /** 6/7 段 cron 中 day-of-week 的段下标（秒 分 时 日 月 周 [年]） */
        private const val DAY_OF_WEEK_INDEX = 5

        /**
         * 归一化 CRON 表达式（兼容 6 段 Spring 风格）
         *
         * 规则：
         * 1. trim；
         * 2. 段数须为 6（秒 分 时 日 月 周）或 7（带年），否则抛 [IllegalArgumentException]；
         * 3. dom 与 dow 同时为 `*` 时把 dow 置 `?`（Quartz 要求二者至多一个为具体值，Spring 6 段
         *    cron 常见的双 `*` 写法直接交 Quartz 会抛错）；
         * 4. 其余原样返回。
         */
        fun normalizeCron(cron: String): String {
            val trimmed = cron.trim()
            val segments = trimmed.split(Regex("\\s+"))

            if (segments.size != 6 && segments.size != 7) {
                throw IllegalArgumentException(
                    "CRON 表达式段数须为 6 或 7（秒 分 时 日 月 周 [年]），实际 ${segments.size} 段：$trimmed"
                )
            }

            // dom 与 dow 同时 * 时 dow 置 ?，两者语义等价（任一天），但 Quartz 只接受这种写法
            if (segments[DAY_OF_MONTH_INDEX] == "*" && segments[DAY_OF_WEEK_INDEX] == "*") {
                return segments.toMutableList()
                    .also { it[DAY_OF_WEEK_INDEX] = "?" }
                    .joinToString(" ")
            }
            return trimmed
        }
    }

    /**
     * 添加 Job 到 Quartz 中
     *
     * @param jobId 任务编号
     * @param jobHandlerName 任务处理器的名字
     * @param jobHandlerParam 任务处理器的参数
     * @param cronExpression CRON 表达式（6 段 Spring 风格或 7 段 Quartz 风格，内部先经 [normalizeCron] 归一化；
     *   归一化后仍非法时，Quartz 抛出的 RuntimeException 消息携带归一化后原文）
     * @param retryCount 重试次数
     * @param retryInterval 重试间隔
     * @throws SchedulerException 添加异常
     */
    @Throws(SchedulerException::class)
    fun addJob(
        jobId: Long,
        jobHandlerName: String,
        jobHandlerParam: String?,
        cronExpression: String,
        retryCount: Int,
        retryInterval: Int
    ) {
        validateScheduler()

        // 6 段 Spring cron 先归一化（dom/dow 双 * 置 ?）再交 Quartz
        val normalizedCron = normalizeCron(cronExpression)

        // 创建 JobDetail 对象
        val jobDetail = buildJobDetail(jobId, jobHandlerName)

        // 创建 Trigger 对象
        val trigger = buildTrigger(jobHandlerName, jobHandlerParam, normalizedCron, retryCount, retryInterval)

        // 新增 Job 调度
        scheduler!!.scheduleJob(jobDetail, trigger)
    }

    /**
     * 添加固定间隔 Job 到 Quartz 中（[SimpleTrigger] 无限重复）
     *
     * 与 [addJob] 同构：同一 [JobHandlerInvoker]（@DisallowConcurrentExecution）执行通道，
     * JobDataMap 同样携带任务参数与重试参数，区别仅在触发器形态——
     * 每隔 intervalMs 触发一次、首发延迟 initialDelayMs。
     *
     * @param jobId 任务编号
     * @param jobHandlerName 任务处理器的名字
     * @param jobHandlerParam 任务处理器的参数
     * @param intervalMs 触发间隔（毫秒）
     * @param initialDelayMs 首次触发的延迟（毫秒）
     * @param retryCount 重试次数
     * @param retryInterval 重试间隔
     * @throws SchedulerException 添加异常
     */
    @Throws(SchedulerException::class)
    fun addIntervalJob(
        jobId: Long,
        jobHandlerName: String,
        jobHandlerParam: String?,
        intervalMs: Long,
        initialDelayMs: Long,
        retryCount: Int,
        retryInterval: Int
    ) {
        validateScheduler()

        // 创建 JobDetail 对象（与 cron 版同构，走同一执行通道）
        val jobDetail = buildJobDetail(jobId, jobHandlerName)

        // 创建 SimpleTrigger 对象：repeatForever + 固定间隔 + 首发延迟
        val trigger = TriggerBuilder.newTrigger()
            .withIdentity(jobHandlerName)
            .withSchedule(
                SimpleScheduleBuilder.simpleSchedule()
                    .repeatForever()
                    .withIntervalInMilliseconds(intervalMs)
            )
            .startAt(Date.from(Instant.now().plusMillis(initialDelayMs)))
            .usingJobData(JobDataKeyEnum.JOB_HANDLER_PARAM.name, jobHandlerParam)
            .usingJobData(JobDataKeyEnum.JOB_RETRY_COUNT.name, retryCount)
            .usingJobData(JobDataKeyEnum.JOB_RETRY_INTERVAL.name, retryInterval)
            .build()

        // 新增 Job 调度
        scheduler!!.scheduleJob(jobDetail, trigger)
    }

    /**
     * 更新 Job 到 Quartz
     *
     * @param jobHandlerName 任务处理器的名字
     * @param jobHandlerParam 任务处理器的参数
     * @param cronExpression CRON 表达式
     * @param retryCount 重试次数
     * @param retryInterval 重试间隔
     * @throws SchedulerException 更新异常
     */
    @Throws(SchedulerException::class)
    fun updateJob(
        jobHandlerName: String,
        jobHandlerParam: String?,
        cronExpression: String,
        retryCount: Int,
        retryInterval: Int
    ) {
        validateScheduler()
        // 创建新 Trigger 对象
        val newTrigger = buildTrigger(jobHandlerName, jobHandlerParam, cronExpression, retryCount, retryInterval)
        // 修改调度
        scheduler!!.rescheduleJob(TriggerKey(jobHandlerName), newTrigger)
    }

    /**
     * 删除 Quartz 中的 Job
     *
     * @param jobHandlerName 任务处理器的名字
     * @throws SchedulerException 删除异常
     */
    @Throws(SchedulerException::class)
    fun deleteJob(jobHandlerName: String) {
        validateScheduler()
        // 暂停 Trigger 对象
        scheduler!!.pauseTrigger(TriggerKey(jobHandlerName))
        // 取消并删除 Job 调度
        scheduler.unscheduleJob(TriggerKey(jobHandlerName))
        scheduler.deleteJob(JobKey(jobHandlerName))
    }

    /**
     * 暂停 Quartz 中的 Job
     *
     * @param jobHandlerName 任务处理器的名字
     * @throws SchedulerException 暂停异常
     */
    @Throws(SchedulerException::class)
    fun pauseJob(jobHandlerName: String) {
        validateScheduler()
        scheduler!!.pauseJob(JobKey(jobHandlerName))
    }

    /**
     * 启动 Quartz 中的 Job
     *
     * @param jobHandlerName 任务处理器的名字
     * @throws SchedulerException 启动异常
     */
    @Throws(SchedulerException::class)
    fun resumeJob(jobHandlerName: String) {
        validateScheduler()
        scheduler!!.resumeJob(JobKey(jobHandlerName))
        scheduler.resumeTrigger(TriggerKey(jobHandlerName))
    }

    /**
     * 立即触发一次 Quartz 中的 Job（定时调度路径）
     *
     * 触发来源缺省 scheduled、无触发人与请求标识，行为与携带触发来源的
     * [triggerJob] 重载一致
     *
     * @param jobId 任务编号
     * @param jobHandlerName 任务处理器的名字
     * @param jobHandlerParam 任务处理器的参数
     * @throws SchedulerException 触发异常
     */
    @Throws(SchedulerException::class)
    fun triggerJob(jobId: Long, jobHandlerName: String, jobHandlerParam: String?) {
        triggerJob(jobId, jobHandlerName, jobHandlerParam, "scheduled", null, null)
    }

    /**
     * 立即触发一次 Quartz 中的 Job（携带触发来源信息）
     *
     * 触发来源三键随 JobDataMap 进入 [JobHandlerInvoker] 执行通道，
     * 最终经 JobLogFrameworkService.createJobLog 新签名落入任务日志
     *
     * @param jobId 任务编号
     * @param jobHandlerName 任务处理器的名字
     * @param jobHandlerParam 任务处理器的参数
     * @param triggerSource 触发来源：scheduled=定时调度 / manual=手动触发
     * @param triggeredBy 手动触发人（定时调度为 null）
     * @param requestUuid 触发请求的唯一标识（定时调度为 null）
     * @throws SchedulerException 触发异常
     */
    @Throws(SchedulerException::class)
    fun triggerJob(
        jobId: Long,
        jobHandlerName: String,
        jobHandlerParam: String?,
        triggerSource: String,
        triggeredBy: String?,
        requestUuid: String?
    ) {
        validateScheduler()

        // 触发任务
        val data = JobDataMap().apply {
            // 无需重试，所以不设置 retryCount 和 retryInterval
            put(JobDataKeyEnum.JOB_ID.name, jobId)
            put(JobDataKeyEnum.JOB_HANDLER_NAME.name, jobHandlerName)
            put(JobDataKeyEnum.JOB_HANDLER_PARAM.name, jobHandlerParam)
            put(JobDataKeyEnum.TRIGGER_SOURCE.name, triggerSource)
            put(JobDataKeyEnum.TRIGGERED_BY.name, triggeredBy)
            put(JobDataKeyEnum.REQUEST_UUID.name, requestUuid)
        }
        scheduler!!.triggerJob(JobKey(jobHandlerName), data)
    }

    private fun buildJobDetail(jobId: Long, jobHandlerName: String): JobDetail {
        return JobBuilder.newJob(JobHandlerInvoker::class.java)
            .usingJobData(JobDataKeyEnum.JOB_ID.name, jobId)
            .usingJobData(JobDataKeyEnum.JOB_HANDLER_NAME.name, jobHandlerName)
            .withIdentity(jobHandlerName)
            .build()
    }

    private fun buildTrigger(
        jobHandlerName: String,
        jobHandlerParam: String?,
        cronExpression: String,
        retryCount: Int,
        retryInterval: Int
    ): Trigger {
        return TriggerBuilder.newTrigger()
            .withIdentity(jobHandlerName)
            .withSchedule(CronScheduleBuilder.cronSchedule(cronExpression))
            .usingJobData(JobDataKeyEnum.JOB_HANDLER_PARAM.name, jobHandlerParam)
            .usingJobData(JobDataKeyEnum.JOB_RETRY_COUNT.name, retryCount)
            .usingJobData(JobDataKeyEnum.JOB_RETRY_INTERVAL.name, retryInterval)
            .build()
    }

    private fun validateScheduler() {
        if (scheduler == null) {
            throw IllegalStateException("unilibs-job Scheduler 未装配（spring.quartz 被排除？），定时任务不可用")
        }
    }
}
