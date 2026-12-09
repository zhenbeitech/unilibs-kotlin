package tech.zhenbei.unilibs.job.config

import org.quartz.Scheduler
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.scheduling.annotation.EnableScheduling
import tech.zhenbei.unilibs.job.core.SchedulerManager
import tech.zhenbei.unilibs.job.core.service.JobLogFrameworkService
import tech.zhenbei.unilibs.job.core.service.Slf4jJobLogFrameworkService
import java.util.*

/**
 * 定时任务 Configuration
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
@EnableScheduling // 开启 Spring 自带的定时任务
@EnableConfigurationProperties(UniLibsJobProperties::class)
class QuartzAutoConfiguration {

    companion object {
        private val log = LoggerFactory.getLogger(QuartzAutoConfiguration::class.java)
    }

    @Bean
    fun schedulerManager(scheduler: Optional<Scheduler>): SchedulerManager {
        if (!scheduler.isPresent) {
            log.info("[定时任务 - 已禁用][参考 https://doc.iocoder.cn/job/ 开启]")
            return SchedulerManager(null)
        }
        return SchedulerManager(scheduler.get())
    }

    /**
     * 配置驱动的幂等注册 Runner：消费 unilibs.job.registrations，
     * 以「清单非空才有实际注册动作」为准（空清单时 Runner 空转，无日志无副作用）
     */
    @Bean
    fun jobRegistrationRunner(
        properties: UniLibsJobProperties,
        schedulerManager: SchedulerManager,
        scheduler: Optional<Scheduler>,
        applicationContext: ApplicationContext
    ): JobRegistrationRunner {
        return JobRegistrationRunner(properties, schedulerManager, scheduler.orElse(null), applicationContext)
    }

    /**
     * Job 日志默认实现：下游未提供自定义 JobLogFrameworkService bean 时兜底落 slf4j，
     * 避免 JobHandlerInvoker 因缺 bean 在每次任务触发时才炸；下游提供 DB 实现时让位
     */
    @Bean
    @ConditionalOnMissingBean(JobLogFrameworkService::class)
    fun jobLogFrameworkService(): JobLogFrameworkService {
        return Slf4jJobLogFrameworkService()
    }
}
