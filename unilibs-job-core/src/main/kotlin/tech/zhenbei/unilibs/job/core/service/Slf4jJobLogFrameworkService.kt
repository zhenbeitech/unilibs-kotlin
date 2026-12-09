package tech.zhenbei.unilibs.job.core.service

import org.slf4j.LoggerFactory
import java.time.LocalDateTime
import java.util.concurrent.atomic.AtomicLong

/**
 * Job 日志 Framework Service 的 slf4j 默认实现
 *
 * 下游未提供 JobLogFrameworkService bean（如无 DB 持久化场景）时的兜底：
 * 任务执行过程直接落 slf4j 日志，避免 JobHandlerInvoker 因缺 bean 在每次任务触发时才炸。
 * 日志编号为自 -1 递减的负数占位序列，仅用于区分同一进程内的多次执行，
 * 不与真实 DB 主键空间冲突。下游提供自定义实现时，
 * [tech.zhenbei.unilibs.job.config.QuartzAutoConfiguration] 经 @ConditionalOnMissingBean 让位。
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
class Slf4jJobLogFrameworkService : JobLogFrameworkService {

    companion object {
        private val log = LoggerFactory.getLogger(Slf4jJobLogFrameworkService::class.java)
    }

    /**
     * 占位日志编号：自 -1 起递减（-1、-2、-3…），AtomicLong 保证并发触发下不重号
     */
    private val placeholderLogId = AtomicLong(-1L)

    override fun createJobLog(
        jobId: Long,
        beginTime: LocalDateTime,
        jobHandlerName: String,
        jobHandlerParam: String?,
        executeIndex: Int
    ): Long {
        val logId = placeholderLogId.getAndDecrement()

        log.info(
            "job 开始：handler=<{}> param=<{}> attempt=<{}>",
            jobHandlerName, jobHandlerParam, executeIndex
        )
        return logId
    }

    override fun updateJobLogResultAsync(
        logId: Long,
        endTime: LocalDateTime,
        duration: Int,
        success: Boolean,
        result: String?
    ) {
        val message = "job 结束：logId=<{}> duration=<{}> success=<{}> result=<{}>"
        if (success) {
            log.info(message, logId, duration, success, result)
        } else {
            log.warn(message, logId, duration, success, result)
        }
    }
}
