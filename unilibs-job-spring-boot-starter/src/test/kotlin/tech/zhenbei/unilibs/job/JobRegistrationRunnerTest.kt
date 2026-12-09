package tech.zhenbei.unilibs.job

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.quartz.CronTrigger
import org.quartz.JobKey
import org.quartz.Scheduler
import org.quartz.TriggerKey
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tech.zhenbei.unilibs.job.config.JobRegistrationRunner
import tech.zhenbei.unilibs.job.config.QuartzAutoConfiguration
import tech.zhenbei.unilibs.job.config.UniLibsJobProperties
import tech.zhenbei.unilibs.job.core.SchedulerManager
import tech.zhenbei.unilibs.job.core.handler.JobHandler
import org.springframework.boot.quartz.autoconfigure.QuartzAutoConfiguration as BootQuartzAutoConfiguration

/**
 * Task 4（配置驱动幂等注册）测试，需求书七条逐字：
 *
 * 1. 同配置跑两次 Runner 不抛且 trigger 存在唯一
 * 2. cron 条目改 cron 后重跑 → trigger cron 更新
 * 3. `enabled=false` → 任务被删
 * 4. handler bean 缺失 → WARN 跳过不炸
 * 5. cron+interval 双填 → 抛 IllegalArgumentException
 * 6. 都不填 → 抛 IllegalArgumentException
 * 7. 非法 cron → 抛 IllegalArgumentException 带条目名
 *
 * 真实 Quartz 组装照 U3 测试形态：@SpringBootTest 起 memory Quartz，
 * Runner 以真实 beans（SchedulerManager/Scheduler/ApplicationContext）手工构造后驱动
 * （@SpringBootTest 不执行 ApplicationRunner，配置注册由测试直接触发）
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
class JobRegistrationRunnerTest {

    @Nested
    @SpringBootTest(
        classes = [
            JobRegistrationRunnerTest.RealQuartzConfiguration::class,
            QuartzAutoConfiguration::class
        ]
    )
    inner class RealQuartzRegistration {

        @Autowired
        private lateinit var schedulerManager: SchedulerManager

        @Autowired
        private lateinit var scheduler: Scheduler

        @Autowired
        private lateinit var applicationContext: ApplicationContext

        // ------------------------------------------------------------------
        // ① 双跑幂等：同配置跑两次不抛且 trigger 存在唯一（cron + interval 各一条）
        // ------------------------------------------------------------------

        @Test
        fun doubleRunWithSameConfigIsIdempotent() {
            val runner = runnerOf(
                cronRegistration("configRegisteredJobHandler", "0 0 3 * * *"),
                intervalRegistration("configRegisteredIntervalJobHandler", 60_000L)
            )

            runner.run(DefaultApplicationArguments())
            runner.run(DefaultApplicationArguments())

            val cronTrigger = scheduler.getTrigger(TriggerKey("configRegisteredJobHandler"))
            assertTrue(cronTrigger is CronTrigger, "cron 条目注册后 trigger 应是 CronTrigger")
            assertEquals("0 0 3 * * ?", (cronTrigger as CronTrigger).cronExpression, "cron 须为归一化后的值")

            assertTrue(
                scheduler.checkExists(JobKey("configRegisteredJobHandler")),
                "双跑后 cron 条目任务仍存在"
            )
            assertEquals(
                1,
                scheduler.getTriggersOfJob(JobKey("configRegisteredJobHandler")).size,
                "双跑后同 key 只有一个 trigger（先删后建幂等）"
            )

            assertTrue(
                scheduler.checkExists(JobKey("configRegisteredIntervalJobHandler")),
                "双跑后 interval 条目任务仍存在"
            )
            assertEquals(
                1,
                scheduler.getTriggersOfJob(JobKey("configRegisteredIntervalJobHandler")).size,
                "双跑后同 key 只有一个 trigger（先删后建幂等）"
            )
        }

        // ------------------------------------------------------------------
        // ② cron 更新生效：改 cron 后重跑 → trigger cron 更新
        // ------------------------------------------------------------------

        @Test
        fun rerunWithChangedCronReplacesTrigger() {
            runnerOf(cronRegistration("configRegisteredJobHandler", "0 0 3 * * *"))
                .run(DefaultApplicationArguments())

            runnerOf(cronRegistration("configRegisteredJobHandler", "0 0 4 * * *"))
                .run(DefaultApplicationArguments())

            val trigger = scheduler.getTrigger(TriggerKey("configRegisteredJobHandler"))
            assertTrue(trigger is CronTrigger, "重跑后 trigger 应仍是 CronTrigger")
            assertEquals("0 0 4 * * ?", (trigger as CronTrigger).cronExpression, "重跑后 cron 须更新为新值")
        }

        // ------------------------------------------------------------------
        // ③ enabled=false → 任务被删
        // ------------------------------------------------------------------

        @Test
        fun disabledEntryRemovesExistingJob() {
            runnerOf(cronRegistration("configRegisteredJobHandler", "0 0 3 * * *"))
                .run(DefaultApplicationArguments())
            assertTrue(scheduler.checkExists(JobKey("configRegisteredJobHandler")), "前置：任务已注册")

            runnerOf(cronRegistration("configRegisteredJobHandler", "0 0 3 * * *", enabled = false))
                .run(DefaultApplicationArguments())

            assertFalse(scheduler.checkExists(JobKey("configRegisteredJobHandler")), "enabled=false 后任务须被删除")
            assertNull(
                scheduler.getTrigger(TriggerKey("configRegisteredJobHandler")),
                "enabled=false 后 trigger 须一并消失"
            )
        }

        // ------------------------------------------------------------------
        // ④ handler bean 缺失 → WARN 跳过不炸（同批好条目照常注册）
        // ------------------------------------------------------------------

        @Test
        fun missingHandlerBeanIsSkippedWithoutFailure() {
            val runner = runnerOf(
                cronRegistration("noSuchJobHandler", "0 0 3 * * *"),
                cronRegistration("configRegisteredJobHandler", "0 0 3 * * *")
            )

            runner.run(DefaultApplicationArguments())

            assertFalse(scheduler.checkExists(JobKey("noSuchJobHandler")), "缺 bean 的条目不得注册")
            assertTrue(
                scheduler.checkExists(JobKey("configRegisteredJobHandler")),
                "同批有效条目须照常注册（跳过不炸启动）"
            )
        }

        // ------------------------------------------------------------------
        // ⑤ cron + interval 双填 → IAE
        // ------------------------------------------------------------------

        @Test
        fun cronAndIntervalTogetherFailFast() {
            val runner = runnerOf(
                UniLibsJobProperties.Registration().apply {
                    handlerName = "configRegisteredJobHandler"
                    cron = "0 0 3 * * *"
                    intervalMs = 5_000L
                }
            )

            assertThrows<IllegalArgumentException> {
                runner.run(DefaultApplicationArguments())
            }
        }

        // ------------------------------------------------------------------
        // ⑥ cron 与 interval 都不填 → IAE
        // ------------------------------------------------------------------

        @Test
        fun neitherCronNorIntervalFailsFast() {
            val runner = runnerOf(
                UniLibsJobProperties.Registration().apply {
                    handlerName = "configRegisteredJobHandler"
                }
            )

            assertThrows<IllegalArgumentException> {
                runner.run(DefaultApplicationArguments())
            }
        }

        // ------------------------------------------------------------------
        // ⑦ 非法 cron → IAE 且消息带条目名
        // ------------------------------------------------------------------

        @Test
        fun invalidCronFailsFastWithEntryName() {
            // 6 段、段数合法但小时位 25 非法：段数归一化不拦，须由 isValidExpression 预检拦下
            val runner = runnerOf(
                UniLibsJobProperties.Registration().apply {
                    handlerName = "configRegisteredJobHandler"
                    cron = "0 0 25 * * *"
                }
            )

            val exception = assertThrows<IllegalArgumentException> {
                runner.run(DefaultApplicationArguments())
            }
            assertTrue(
                exception.message!!.contains("registrations[0]") &&
                        exception.message!!.contains("configRegisteredJobHandler"),
                "异常消息须带条目名（序号 + handlerName），实际: ${exception.message}"
            )
        }

        // ------------------------------------------------------------------
        // 测试基建
        // ------------------------------------------------------------------

        private fun runnerOf(vararg registrations: UniLibsJobProperties.Registration): JobRegistrationRunner {
            val properties = UniLibsJobProperties().apply {
                this.registrations = registrations.toList()
            }
            return JobRegistrationRunner(properties, schedulerManager, scheduler, applicationContext)
        }

        private fun cronRegistration(handlerName: String, cron: String, enabled: Boolean = true) =
            UniLibsJobProperties.Registration().apply {
                this.handlerName = handlerName
                this.cron = cron
                this.enabled = enabled
            }

        private fun intervalRegistration(handlerName: String, intervalMs: Long) =
            UniLibsJobProperties.Registration().apply {
                this.handlerName = handlerName
                this.intervalMs = intervalMs
            }
    }

    /**
     * 引入 Boot 的 Quartz 自动配置（默认 RAMJobStore 的 memory Scheduler），
     * 并提供一个真实的 JobHandler bean 供注册链路做存在性检查
     */
    @Configuration
    @ImportAutoConfiguration(BootQuartzAutoConfiguration::class)
    class RealQuartzConfiguration {

        @Bean("configRegisteredJobHandler")
        fun configRegisteredJobHandler(): JobHandler = object : JobHandler {
            override fun execute(param: String?): String? = "ok"
        }

        @Bean("configRegisteredIntervalJobHandler")
        fun configRegisteredIntervalJobHandler(): JobHandler = object : JobHandler {
            override fun execute(param: String?): String? = "ok-interval"
        }
    }
}
