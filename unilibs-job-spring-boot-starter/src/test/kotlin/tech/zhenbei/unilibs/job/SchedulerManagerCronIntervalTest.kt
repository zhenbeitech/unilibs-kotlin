package tech.zhenbei.unilibs.job

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.quartz.CronTrigger
import org.quartz.Scheduler
import org.quartz.SimpleTrigger
import org.quartz.TriggerKey
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Configuration
import tech.zhenbei.unilibs.job.config.QuartzAutoConfiguration
import tech.zhenbei.unilibs.job.core.SchedulerManager
import tech.zhenbei.unilibs.job.core.enums.JobDataKeyEnum
import java.time.Instant
import org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration as BootQuartzAutoConfiguration

/**
 * Task 3（addIntervalJob + cron 归一化）测试：
 *
 * cron 归一化（纯函数，照需求书六例之 ①-④）：
 * 1. dom 与 dow 同时 `*` 时 dow 置 `?`（6 段 Spring cron 兼容 Quartz）
 * 2. 步进表达式同样命中双 `*` 规则
 * 3. 7 段（带年）原样返回
 * 4. 段数非 6/7 抛 IllegalArgumentException
 *
 * 真实调度（照 JobModuleTest 组装：@SpringBootTest 起 memory Quartz）：
 * 5. addJob 用 6 段双 `*` cron 成功注册，trigger 取出 cron 不炸
 * 6. addIntervalJob 注册后 trigger 为 SimpleTrigger、startAt > now、repeatInterval = intervalMs
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
class SchedulerManagerCronIntervalTest {

    // ------------------------------------------------------------------
    // cron 归一化：normalizeCron 纯函数
    // ------------------------------------------------------------------

    @Test
    fun normalizeCronReplacesDoubleStarDowWithQuestionMark() {
        assertEquals(
            "0 0 3 * * ?",
            SchedulerManager.normalizeCron("0 0 3 * * *"),
            "dom 与 dow 同时 * 时 dow 须置 ?"
        )
    }

    @Test
    fun normalizeCronAppliesDoubleStarRuleToStepExpressions() {
        assertEquals(
            "0 */10 * * * ?",
            SchedulerManager.normalizeCron("0 */10 * * * *"),
            "步进表达式同样命中双 * 规则"
        )
    }

    @Test
    fun normalizeCronKeepsSevenSegmentExpressionAsIs() {
        assertEquals(
            "0 0 3 * * ? 2030",
            SchedulerManager.normalizeCron("0 0 3 * * ? 2030"),
            "7 段（带年）合法表达式须原样返回"
        )
    }

    @Test
    fun normalizeCronRejectsExpressionsWithoutSixOrSevenSegments() {
        assertThrows<IllegalArgumentException> {
            SchedulerManager.normalizeCron("bad")
        }
    }

    // ------------------------------------------------------------------
    // 真实调度：@SpringBootTest 起 memory Quartz，经 SchedulerManager 注册
    // ------------------------------------------------------------------

    /**
     * Boot 的 QuartzAutoConfiguration 经 @ImportAutoConfiguration 引入（提供真实 memory Scheduler，
     * 且以 FQN 为 bean 名、与本仓同名配置类不冲突），我们的 QuartzAutoConfiguration 装配
     * SchedulerManager 与 slf4j 日志兜底
     */
    @Nested
    @SpringBootTest(
        classes = [
            SchedulerManagerCronIntervalTest.RealQuartzConfiguration::class,
            QuartzAutoConfiguration::class
        ]
    )
    inner class RealQuartzScheduling {

        @Autowired
        private lateinit var schedulerManager: SchedulerManager

        @Autowired
        private lateinit var scheduler: Scheduler

        /**
         * 6 段 Spring cron（双 *）经 addJob 注册成功：trigger 是 CronTrigger，
         * 取出的 cron 为归一化后的 `0 0 3 * * ?`
         */
        @Test
        fun addJobRegistersSixSegmentSpringCronAfterNormalization() {
            schedulerManager.addJob(1L, "cronSixSegmentTestJob", null, "0 0 3 * * *", 0, 0)

            val trigger = scheduler.getTrigger(TriggerKey("cronSixSegmentTestJob"))
            assertTrue(trigger is CronTrigger, "注册后的 trigger 应是 CronTrigger，实际: ${trigger?.javaClass}")
            assertEquals("0 0 3 * * ?", (trigger as CronTrigger).cronExpression, "取出的 cron 须是归一化后的值")
        }

        /**
         * addIntervalJob 注册后：trigger 为 SimpleTrigger、startAt 晚于当前时刻（initialDelay 生效）、
         * repeatInterval = intervalMs；JobDataMap（含重试参数）与 cron 版同构
         */
        @Test
        fun addIntervalJobRegistersRepeatingSimpleTrigger() {
            schedulerManager.addIntervalJob(2L, "intervalTestJob", "param-a", 60_000L, 5_000L, 3, 200)

            val trigger = scheduler.getTrigger(TriggerKey("intervalTestJob"))
            assertTrue(trigger is SimpleTrigger, "注册后的 trigger 应是 SimpleTrigger，实际: ${trigger?.javaClass}")

            trigger as SimpleTrigger
            assertEquals(60_000L, trigger.repeatInterval, "repeatInterval 须等于 intervalMs")
            assertEquals(
                SimpleTrigger.REPEAT_INDEFINITELY,
                trigger.repeatCount,
                "repeatForever 对应 repeatCount = REPEAT_INDEFINITELY"
            )
            assertTrue(
                trigger.startTime.toInstant().isAfter(Instant.now()),
                "startAt 须晚于当前时刻（initialDelayMs = 5s 生效），实际: ${trigger.startTime}"
            )

            // JobDataMap 与 cron 版同构：trigger 侧携带 param 与重试参数
            assertEquals("param-a", trigger.jobDataMap.getString(JobDataKeyEnum.JOB_HANDLER_PARAM.name))
            assertEquals(3, trigger.jobDataMap.getInt(JobDataKeyEnum.JOB_RETRY_COUNT.name))
            assertEquals(200, trigger.jobDataMap.getInt(JobDataKeyEnum.JOB_RETRY_INTERVAL.name))
        }
    }

    // ------------------------------------------------------------------
    // 测试基建
    // ------------------------------------------------------------------

    /**
     * 引入 Boot 的 Quartz 自动配置：默认 RAMJobStore 的 memory Scheduler，
     * 供 SchedulerManager 真实注册（与下游应用的调度器装配形态一致）
     */
    @Configuration
    @ImportAutoConfiguration(BootQuartzAutoConfiguration::class)
    class RealQuartzConfiguration
}
