package tech.zhenbei.unilibs.job

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tech.zhenbei.unilibs.job.config.QuartzAutoConfiguration
import tech.zhenbei.unilibs.job.core.service.JobLogFrameworkService
import tech.zhenbei.unilibs.job.core.service.Slf4jJobLogFrameworkService
import java.time.LocalDateTime

/**
 * Task 2（slf4j 默认任务日志实现）装配语义测试（@SpringBootTest，照 AsyncAndSchedulerGuardTest 形态：
 * @Nested inner class 各自 context）：
 * 1. 容器无自定义 JobLogFrameworkService 时，QuartzAutoConfiguration 自动装配 Slf4j 实现
 * 2. 下游注册自定义 bean 时，@ConditionalOnMissingBean 让位，注入自定义实现
 *
 * （行为契约——占位 id 序列 + slf4j 日志内容——2026-10-14 随 unilibs-job-core 拆分
 * 迁至 core 模块同名测试。）
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
class Slf4jJobLogTest {

    // ------------------------------------------------------------------
    // 装配语义：Spring context 注入谁
    // ------------------------------------------------------------------

    /**
     * 仅有 QuartzAutoConfiguration 的 context：注入的 JobLogFrameworkService 须是 Slf4j 兜底实现
     */
    @Nested
    @SpringBootTest(classes = [QuartzAutoConfiguration::class])
    inner class DefaultSlf4jImplementation {

        @Autowired
        private lateinit var jobLogFrameworkService: JobLogFrameworkService

        @Test
        fun injectsSlf4jImplementationWhenNoCustomBean() {
            assertTrue(
                jobLogFrameworkService is Slf4jJobLogFrameworkService,
                "无自定义 bean 时注入的应是 Slf4jJobLogFrameworkService，实际: ${jobLogFrameworkService::class.qualifiedName}"
            )
        }
    }

    /**
     * 注册自定义 bean 的 context：@ConditionalOnMissingBean 让位，注入的是自定义实现
     *
     * 自定义配置类排在 QuartzAutoConfiguration 之前——与真实应用一致（用户 bean 先于自动配置注册），
     * 保证条件求值时能看到自定义 bean
     */
    @Nested
    @SpringBootTest(classes = [Slf4jJobLogTest.CustomConfiguration::class, QuartzAutoConfiguration::class])
    inner class CustomBeanTakesPrecedence {

        @Autowired
        private lateinit var jobLogFrameworkService: JobLogFrameworkService

        @Test
        fun injectsCustomImplementationWhenProvided() {
            assertTrue(
                jobLogFrameworkService is Slf4jJobLogTest.CustomJobLogFrameworkService,
                "有自定义 bean 时注入的应是自定义实现（让位），实际: ${jobLogFrameworkService::class.qualifiedName}"
            )
        }
    }

    // ------------------------------------------------------------------
    // 测试基建
    // ------------------------------------------------------------------

    @Configuration
    class CustomConfiguration {

        @Bean
        fun customJobLogFrameworkService(): JobLogFrameworkService {
            return CustomJobLogFrameworkService()
        }
    }

    /**
     * 下游自定义实现标记类：createJobLog 固定返回正数 42，与 slf4j 实现的负数占位 id 相区分
     */
    class CustomJobLogFrameworkService : JobLogFrameworkService {

        override fun createJobLog(
            jobId: Long,
            beginTime: LocalDateTime,
            jobHandlerName: String,
            jobHandlerParam: String?,
            executeIndex: Int
        ): Long = 42L

        override fun updateJobLogResultAsync(
            logId: Long,
            endTime: LocalDateTime,
            duration: Int,
            success: Boolean,
            result: String?
        ) {
            // 自定义实现不落 slf4j，空实现即可（本测试只验证让位语义）
        }
    }
}
