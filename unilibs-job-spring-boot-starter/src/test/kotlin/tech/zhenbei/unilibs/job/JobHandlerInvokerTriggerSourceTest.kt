package tech.zhenbei.unilibs.job

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.quartz.JobDataMap
import org.quartz.JobKey
import org.quartz.Scheduler
import org.quartz.impl.StdSchedulerFactory
import org.quartz.spi.JobFactory
import org.springframework.context.ApplicationContext
import org.springframework.test.util.ReflectionTestUtils
import tech.zhenbei.unilibs.job.core.SchedulerManager
import tech.zhenbei.unilibs.job.core.enums.JobDataKeyEnum
import tech.zhenbei.unilibs.job.core.handler.JobHandler
import tech.zhenbei.unilibs.job.core.handler.JobHandlerInvoker
import tech.zhenbei.unilibs.job.core.service.JobLogFrameworkService
import java.time.LocalDateTime
import java.util.*
import java.util.concurrent.atomic.AtomicInteger

/**
 * Task 2（触发来源三键）JobHandlerInvoker 测试：内存 Quartz（StdSchedulerFactory + RAMJobStore）
 * 直跑 [JobHandlerInvoker]，不经 Spring 容器——SPI 用记录式 fake（与仓内既有测试的手写 fake
 * 同一先例；Mockito 的 any() 在 Kotlin 非空参数位与 SPI 签名不兼容）、JobHandler 经最小
 * ApplicationContext stub（仅 stub getBean）提供，invoker 实例在自定义 JobFactory 里
 * 经 ReflectionTestUtils 预注入两个依赖：
 *
 * 1. 手动触发携带三键（TRIGGER_SOURCE/TRIGGERED_BY/REQUEST_UUID）→ SPI 收到 ("manual", "alice", "req-1")
 * 2. 不带键的触发 → SPI 收到缺省 ("scheduled", null, null)
 * 3. 携带 param 的 refire 重试（retryCount=1 + handler 首次抛异常）→ 第二次执行仍读到同一 param 覆盖值
 *
 * @author zhenbei.tech
 * @since 2026-10-14
 */
class JobHandlerInvokerTriggerSourceTest {

    private var scheduler: Scheduler? = null

    @AfterEach
    fun shutdownScheduler() {
        scheduler?.shutdown(true)
        scheduler = null
    }

    // ------------------------------------------------------------------
    // ① 手动触发三键 → SPI 收到 ("manual", "alice", "req-1")
    // ------------------------------------------------------------------

    @Test
    fun manualTriggerKeysReachJobLogSPI() {
        val recorder = RecordingJobLogFrameworkService()
        val scheduler = newSchedulerWith(recorder, okJobHandler()).also { this.scheduler = it }
        val schedulerManager = SchedulerManager(scheduler)

        schedulerManager.addJob(77L, "sourceKeysJobHandler", "cron-param", "0 0 3 * * ?", 0, 0)
        scheduler.triggerJob(
            JobKey("sourceKeysJobHandler"),
            JobDataMap().apply {
                put(JobDataKeyEnum.TRIGGER_SOURCE.name, "manual")
                put(JobDataKeyEnum.TRIGGERED_BY.name, "alice")
                put(JobDataKeyEnum.REQUEST_UUID.name, "req-1")
            }
        )

        val calls = recorder.awaitCreateJobLogCalls(expectedCount = 1)
        assertEquals(1, calls.size, "应只执行一次、只记一次 Job 日志")

        val call = calls.single()
        assertEquals(77L, call.jobId)
        assertEquals("sourceKeysJobHandler", call.jobHandlerName)
        assertNull(
            call.jobHandlerParam,
            "触发数据不携带 JOB_HANDLER_PARAM 时 param 须为 null（瞬时触发器的 JobDataMap 不合并 cron 触发器的 map）"
        )
        assertEquals(1, call.executeIndex)
        assertEquals("manual", call.triggerSource, "触发携带 TRIGGER_SOURCE=manual 须原样到达 SPI")
        assertEquals("alice", call.triggeredBy, "触发携带 TRIGGERED_BY=alice 须原样到达 SPI")
        assertEquals("req-1", call.requestUuid, "触发携带 REQUEST_UUID=req-1 须原样到达 SPI")
    }

    // ------------------------------------------------------------------
    // ② 不带键的触发 → SPI 收到缺省 ("scheduled", null, null)
    // ------------------------------------------------------------------

    @Test
    fun missingKeysFallBackToScheduledDefaults() {
        val recorder = RecordingJobLogFrameworkService()
        val scheduler = newSchedulerWith(recorder, okJobHandler()).also { this.scheduler = it }
        val schedulerManager = SchedulerManager(scheduler)

        schedulerManager.addJob(88L, "defaultKeysJobHandler", null, "0 0 3 * * ?", 0, 0)
        // 触发不携带任何键（data 传 null），invoker 须自己缺省
        scheduler.triggerJob(JobKey("defaultKeysJobHandler"), null)

        val calls = recorder.awaitCreateJobLogCalls(expectedCount = 1)
        assertEquals(1, calls.size, "应只执行一次、只记一次 Job 日志")

        val call = calls.single()
        assertEquals(88L, call.jobId)
        assertEquals("defaultKeysJobHandler", call.jobHandlerName)
        assertNull(call.jobHandlerParam, "未提供 param 时 jobHandlerParam 须为 null")
        assertEquals(1, call.executeIndex)
        assertEquals("scheduled", call.triggerSource, "缺 TRIGGER_SOURCE 键须缺省 scheduled")
        assertNull(call.triggeredBy, "缺 TRIGGERED_BY 键须缺省 null")
        assertNull(call.requestUuid, "缺 REQUEST_UUID 键须缺省 null")
    }

    // ------------------------------------------------------------------
    // ③ refire 重试 → 第二次执行仍读到同一 param 覆盖值
    // ------------------------------------------------------------------

    @Test
    fun refireRetryKeepsTriggerParamOverride() {
        val recorder = RecordingJobLogFrameworkService()
        val handler = FirstCallFailingJobHandler()
        val scheduler = newSchedulerWith(recorder, handler).also { this.scheduler = it }
        val schedulerManager = SchedulerManager(scheduler)

        // retryCount=1 + retryInterval=0 + 首次抛异常：驱动 refire 立即重试一次
        //（瞬时触发器的 JobDataMap 不合并 cron 触发器的 map，重试参数须随触发数据自带）
        schedulerManager.addJob(99L, "refireJobHandler", "scheduled-param", "0 0 3 * * ?", 1, 0)
        scheduler.triggerJob(
            JobKey("refireJobHandler"),
            JobDataMap().apply {
                put(JobDataKeyEnum.JOB_HANDLER_PARAM.name, "manual-override-param")
                put(JobDataKeyEnum.JOB_RETRY_COUNT.name, 1)
                put(JobDataKeyEnum.JOB_RETRY_INTERVAL.name, 0)
                put(JobDataKeyEnum.TRIGGER_SOURCE.name, "manual")
                put(JobDataKeyEnum.TRIGGERED_BY.name, "alice")
                put(JobDataKeyEnum.REQUEST_UUID.name, "req-refire")
            }
        )

        val calls = recorder.awaitCreateJobLogCalls(expectedCount = 2)
        assertEquals(2, handler.calls.get(), "handler 须真的重试到第二次执行")

        val first = calls[0]
        val second = calls[1]
        assertEquals("manual-override-param", first.jobHandlerParam, "首次执行读触发携带的 param 覆盖值")
        assertEquals("manual-override-param", second.jobHandlerParam, "refire 第二次执行仍读同一 param 覆盖值")
        assertEquals(1, first.executeIndex)
        assertEquals(2, second.executeIndex, "第二次执行 executeIndex 须为 2（refireCount + 1）")
        assertEquals("manual", second.triggerSource, "refire 后触发来源仍为 manual")
    }

    // ------------------------------------------------------------------
    // 测试基建
    // ------------------------------------------------------------------

    /**
     * 起一台内存 Quartz（RAMJobStore）：JobHandler 经最小 ApplicationContext stub（仅 stub
     * getBean(name, JobHandler::class.java)）提供；自定义 JobFactory 为每次实例化的
     * [JobHandlerInvoker] 预注入 jobLogFrameworkService 与 applicationContext（不经 Spring 容器）
     */
    private fun newSchedulerWith(jobLogFrameworkService: JobLogFrameworkService, handler: JobHandler): Scheduler {
        val properties = Properties().apply {
            setProperty(
                "org.quartz.scheduler.instanceName",
                "invokerTriggerSourceTest-${INSTANCE_SEQUENCE.incrementAndGet()}"
            )
            setProperty("org.quartz.scheduler.instanceId", "AUTO")
            setProperty("org.quartz.threadPool.class", "org.quartz.simpl.SimpleThreadPool")
            setProperty("org.quartz.threadPool.threadCount", "2")
            setProperty("org.quartz.jobStore.class", "org.quartz.simpl.RAMJobStore")
        }
        val scheduler = StdSchedulerFactory(properties).scheduler

        val applicationContext = Mockito.mock(ApplicationContext::class.java)
        Mockito.doReturn(handler)
            .`when`(applicationContext)
            .getBean(Mockito.anyString(), Mockito.eq(JobHandler::class.java))

        scheduler.setJobFactory(
            JobFactory { _, _ ->
                val invoker = JobHandlerInvoker()
                ReflectionTestUtils.setField(invoker, "jobLogFrameworkService", jobLogFrameworkService)
                ReflectionTestUtils.setField(invoker, "applicationContext", applicationContext)
                invoker
            }
        )
        scheduler.start()
        return scheduler
    }

    /** createJobLog 的一次调用记录（8 个实参全量；5 参旧签名路径触发来源三字段为 null） */
    private data class RecordedJobLog(
        val jobId: Long,
        val beginTime: LocalDateTime,
        val jobHandlerName: String,
        val jobHandlerParam: String?,
        val executeIndex: Int,
        val triggerSource: String?,
        val triggeredBy: String?,
        val requestUuid: String?
    )

    /**
     * 记录式 SPI fake：createJobLog 新旧签名分别记录（据此可断言 invoker 走的是新签名），
     * updateJobLogResultAsync 空操作；awaitCreateJobLogCalls 轮询等待异步执行到位
     */
    private class RecordingJobLogFrameworkService : JobLogFrameworkService {

        private val lock = Any()
        private val recorded = mutableListOf<RecordedJobLog>()
        private val logIdSequence = AtomicInteger()

        override fun createJobLog(
            jobId: Long,
            beginTime: LocalDateTime,
            jobHandlerName: String,
            jobHandlerParam: String?,
            executeIndex: Int
        ): Long = record(
            RecordedJobLog(jobId, beginTime, jobHandlerName, jobHandlerParam, executeIndex, null, null, null)
        )

        override fun createJobLog(
            jobId: Long,
            beginTime: LocalDateTime,
            jobHandlerName: String,
            jobHandlerParam: String?,
            executeIndex: Int,
            triggerSource: String,
            triggeredBy: String?,
            requestUuid: String?
        ): Long = record(
            RecordedJobLog(
                jobId,
                beginTime,
                jobHandlerName,
                jobHandlerParam,
                executeIndex,
                triggerSource,
                triggeredBy,
                requestUuid
            )
        )

        override fun updateJobLogResultAsync(
            logId: Long,
            endTime: LocalDateTime,
            duration: Int,
            success: Boolean,
            result: String?
        ) {
            // 空操作：本测试只关心 createJobLog 收到的实参
        }

        fun createJobLogCalls(): List<RecordedJobLog> = synchronized(lock) { recorded.toList() }

        /** 轮询等待至少 count 次 createJobLog，超时返回当前记录（数量断言给出明确失败） */
        fun awaitCreateJobLogCalls(expectedCount: Int, timeoutMillis: Long = 5_000): List<RecordedJobLog> {
            val deadline = System.currentTimeMillis() + timeoutMillis
            while (System.currentTimeMillis() < deadline && createJobLogCalls().size < expectedCount) {
                Thread.sleep(10)
            }
            return createJobLogCalls()
        }

        private fun record(jobLog: RecordedJobLog): Long = synchronized(lock) {
            recorded += jobLog
            logIdSequence.incrementAndGet().toLong()
        }
    }

    private fun okJobHandler(): JobHandler = object : JobHandler {
        override fun execute(param: String?): String? = "ok:$param"
    }

    /** 首次执行抛异常、之后成功的 handler（驱动 refire 重试） */
    private class FirstCallFailingJobHandler : JobHandler {

        val calls = AtomicInteger()

        override fun execute(param: String?): String? {
            if (calls.incrementAndGet() == 1) {
                throw IllegalStateException("首次执行失败（测试驱动 refire）")
            }
            return "second-call-ok"
        }
    }

    companion object {
        private val INSTANCE_SEQUENCE = AtomicInteger()
    }
}
