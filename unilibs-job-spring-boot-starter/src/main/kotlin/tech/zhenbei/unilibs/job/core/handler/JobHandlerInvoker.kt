package tech.zhenbei.unilibs.job.core.handler

import cn.hutool.v7.core.date.TimeUtil
import cn.hutool.v7.core.exception.ExceptionUtil.getRootCauseMessage
import cn.hutool.v7.core.lang.Assert
import cn.hutool.v7.core.thread.ThreadUtil
import jakarta.annotation.Resource
import org.quartz.DisallowConcurrentExecution
import org.quartz.JobExecutionContext
import org.quartz.JobExecutionException
import org.quartz.PersistJobDataAfterExecution
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationContext
import org.springframework.scheduling.quartz.QuartzJobBean
import tech.zhenbei.unilibs.job.core.enums.JobDataKeyEnum
import tech.zhenbei.unilibs.job.core.service.JobLogFrameworkService
import java.time.LocalDateTime

/**
 * 基础 Job 调用者，负责调用 [JobHandler.execute] 执行任务
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@DisallowConcurrentExecution
@PersistJobDataAfterExecution
class JobHandlerInvoker : QuartzJobBean() {

    companion object {
        private val log = LoggerFactory.getLogger(JobHandlerInvoker::class.java)
    }

    @Resource
    private lateinit var applicationContext: ApplicationContext

    @Resource
    private lateinit var jobLogFrameworkService: JobLogFrameworkService

    @Throws(JobExecutionException::class)
    override fun executeInternal(executionContext: JobExecutionContext) {
        // 第一步，获得 Job 数据
        val jobId = executionContext.mergedJobDataMap.getLong(JobDataKeyEnum.JOB_ID.name)
        val jobHandlerName = executionContext.mergedJobDataMap.getString(JobDataKeyEnum.JOB_HANDLER_NAME.name)
        val jobHandlerParam = executionContext.mergedJobDataMap.getString(JobDataKeyEnum.JOB_HANDLER_PARAM.name)
        val refireCount = executionContext.refireCount
        val retryCount = executionContext.mergedJobDataMap.getOrDefault(JobDataKeyEnum.JOB_RETRY_COUNT.name, 0) as Int
        val retryInterval =
            executionContext.mergedJobDataMap.getOrDefault(JobDataKeyEnum.JOB_RETRY_INTERVAL.name, 0) as Int

        // 触发来源三键：手动触发（SchedulerManager.triggerJob 新重载）携带，
        // 定时调度与缺省路径按 scheduled 处理
        val triggerSource =
            executionContext.mergedJobDataMap.getOrDefault(JobDataKeyEnum.TRIGGER_SOURCE.name, "scheduled") as String
        val triggeredBy =
            executionContext.mergedJobDataMap.getOrDefault(JobDataKeyEnum.TRIGGERED_BY.name, null) as String?
        val requestUuid =
            executionContext.mergedJobDataMap.getOrDefault(JobDataKeyEnum.REQUEST_UUID.name, null) as String?

        // 第二步，执行任务
        var jobLogId: Long? = null
        val startTime = LocalDateTime.now()
        var data: String? = null
        var exception: Throwable? = null

        try {
            // 记录 Job 日志（初始）
            jobLogId = jobLogFrameworkService.createJobLog(
                jobId,
                startTime,
                jobHandlerName,
                jobHandlerParam,
                refireCount + 1,
                triggerSource,
                triggeredBy,
                requestUuid
            )
            // 执行任务
            data = executeInternal(jobHandlerName, jobHandlerParam)
        } catch (ex: Throwable) {
            exception = ex
        }

        // 第三步，记录执行日志
        updateJobLogResultAsync(jobLogId, startTime, data, exception, executionContext)

        // 第四步，处理有异常的情况
        handleException(exception, refireCount, retryCount, retryInterval)
    }

    @Throws(Exception::class)
    private fun executeInternal(jobHandlerName: String, jobHandlerParam: String?): String? {
        // 获得 JobHandler 对象
        val jobHandler = applicationContext.getBean(jobHandlerName, JobHandler::class.java)
        Assert.notNull(jobHandler, "JobHandler 不会为空")
        // 执行任务
        return jobHandler.execute(jobHandlerParam)
    }

    private fun updateJobLogResultAsync(
        jobLogId: Long?,
        startTime: LocalDateTime,
        data: String?,
        exception: Throwable?,
        executionContext: JobExecutionContext
    ) {
        val endTime = LocalDateTime.now()
        // 处理是否成功
        val success = exception == null
        val resultData = if (!success) {
            getRootCauseMessage(exception)
        } else {
            data
        }

        // 更新日志
        try {
            if (jobLogId != null) {
                jobLogFrameworkService.updateJobLogResultAsync(
                    jobLogId,
                    endTime,
                    TimeUtil.between(startTime, endTime).toMillis().toInt(),
                    success,
                    resultData
                )
            }
        } catch (ex: Exception) {
            log.error(
                "[executeInternal][Job({}) logId({}) 记录执行日志失败({}/{})]",
                executionContext.jobDetail.key, jobLogId, success, resultData
            )
        }
    }

    @Throws(JobExecutionException::class)
    private fun handleException(
        exception: Throwable?,
        refireCount: Int,
        retryCount: Int,
        retryInterval: Int
    ) {
        // 如果有异常，则进行重试
        if (exception == null) {
            return
        }

        // 情况一：如果到达重试上限，则直接抛出异常即可
        if (refireCount >= retryCount) {
            throw JobExecutionException(exception)
        }

        // 情况二：如果未到达重试上限，则 sleep 一定间隔时间，然后重试
        // 这里使用 sleep 来实现，主要还是希望实现比较简单。因为，同一时间，不会存在大量失败的 Job。
        if (retryInterval > 0) {
            ThreadUtil.sleep(retryInterval.toLong())
        }

        // 第二个参数，refireImmediately = true，表示立即重试
        throw JobExecutionException(exception, true)
    }
}
