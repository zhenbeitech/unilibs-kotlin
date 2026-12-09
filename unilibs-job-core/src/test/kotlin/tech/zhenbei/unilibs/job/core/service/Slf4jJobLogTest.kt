package tech.zhenbei.unilibs.job.core.service

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import java.time.LocalDateTime

/**
 * Task 2（slf4j 默认任务日志实现）行为契约测试（2026-10-14 随 unilibs-job-core 拆分自
 * starter 的 Slf4jJobLogTest 迁入；直接构造实例，避免共享 context 单例导致占位 id 断言互相污染）：
 *
 * 1. createJobLog 返回自 -1 递减的占位 id（-1、-2、…）
 * 2. createJobLog 记 INFO「job 开始」、updateJobLogResultAsync 按成功与否记 INFO/WARN「job 结束」
 *
 * （装配语义——@ConditionalOnMissingBean 让位与否——留在 starter 侧 Slf4jJobLogTest，
 * 因 QuartzAutoConfiguration 属 starter。）
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
class Slf4jJobLogTest {

    // ------------------------------------------------------------------
    // 行为契约：占位 id 序列 + slf4j 日志内容
    // ------------------------------------------------------------------

    private var logCapturer: ListAppender<ILoggingEvent>? = null
    private var targetLogger: Logger? = null
    private var originalLevel: Level? = null

    @BeforeEach
    fun attachLogCapturer() {
        val logger = LoggerFactory.getLogger(Slf4jJobLogFrameworkService::class.java) as Logger
        targetLogger = logger
        originalLevel = logger.level
        logger.level = Level.INFO

        val appender = ListAppender<ILoggingEvent>()
        appender.start()
        logger.addAppender(appender)
        logCapturer = appender
    }

    @AfterEach
    fun detachLogCapturer() {
        targetLogger?.detachAppender(logCapturer)
        targetLogger?.level = originalLevel
        logCapturer?.stop()
        logCapturer = null
    }

    @Test
    fun createJobLogReturnsDecreasingPlaceholderIdsStartingAtMinusOne() {
        val service = Slf4jJobLogFrameworkService()

        val id1 = service.createJobLog(1L, LocalDateTime.now(), "demoHandler", "param-a", 1)
        val id2 = service.createJobLog(2L, LocalDateTime.now(), "demoHandler", null, 2)

        assertEquals(-1L, id1, "首次 createJobLog 应返回占位 id -1")
        assertEquals(-2L, id2, "第二次 createJobLog 应返回占位 id -2（自 -1 递减）")
    }

    @Test
    fun logsStartAndResultThroughSlf4j() {
        val service = Slf4jJobLogFrameworkService()

        service.createJobLog(7L, LocalDateTime.now(), "demoHandler", "param-a", 3)
        service.updateJobLogResultAsync(-1L, LocalDateTime.now(), 42, true, "ok")
        service.updateJobLogResultAsync(-2L, LocalDateTime.now(), 99, false, "boom")

        val events = logCapturer!!.list

        // job 开始：INFO，含 handler / param / attempt
        val startEvent = events.first { it.formattedMessage.contains("job 开始") }
        assertEquals(Level.INFO, startEvent.level, "job 开始须记 INFO")
        assertTrue(
            startEvent.formattedMessage.contains("handler=<demoHandler>"),
            "实际: ${startEvent.formattedMessage}"
        )
        assertTrue(startEvent.formattedMessage.contains("param=<param-a>"), "实际: ${startEvent.formattedMessage}")
        assertTrue(startEvent.formattedMessage.contains("attempt=<3>"), "实际: ${startEvent.formattedMessage}")

        // job 结束：success=true → INFO；success=false → WARN
        val successEvent = events.first {
            it.formattedMessage.contains("job 结束") && it.formattedMessage.contains("success=<true>")
        }
        assertEquals(Level.INFO, successEvent.level, "成功的 job 结束须记 INFO")
        assertTrue(successEvent.formattedMessage.contains("logId=<-1>"), "实际: ${successEvent.formattedMessage}")
        assertTrue(successEvent.formattedMessage.contains("duration=<42>"), "实际: ${successEvent.formattedMessage}")

        val failureEvent = events.first {
            it.formattedMessage.contains("job 结束") && it.formattedMessage.contains("success=<false>")
        }
        assertEquals(Level.WARN, failureEvent.level, "失败的 job 结束须记 WARN")
        assertTrue(failureEvent.formattedMessage.contains("result=<boom>"), "实际: ${failureEvent.formattedMessage}")
    }
}
