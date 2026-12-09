package tech.zhenbei.unilibs.job.config

import org.slf4j.LoggerFactory
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.core.task.AsyncTaskExecutor
import org.springframework.core.task.support.TaskExecutorAdapter
import org.springframework.scheduling.annotation.AsyncConfigurer
import org.springframework.scheduling.annotation.EnableAsync
import java.util.concurrent.Executors

/**
 * 虚拟线程异步任务自动配置（JDK 21+）
 * 
 * 当启用虚拟线程时（spring.threads.virtual.enabled=true），
 * 自动配置虚拟线程执行器用于 @Async 方法
 * 
 * 特性：
 * - 无界虚拟线程池，支持百万级并发
 * - 低内存开销（每个虚拟线程仅几 KB）
 * - 适合 I/O 密集型任务
 * 
 * 注意：
 * - 如果项目使用了 unilibs-security，会被 VirtualThreadSecurityConfiguration 覆盖
 * - VirtualThreadSecurityConfiguration 会自动添加 SecurityContext 传递功能
 * 
 * 配置方式：
 * ```yaml
 * spring:
 *   threads:
 *     virtual:
 *       enabled: true
 * ```
 * 
 * @author zhenbei.tech
 * @since 2025-01-07
 */
@AutoConfiguration
@EnableAsync
@ConditionalOnProperty(
    prefix = "spring.threads.virtual",
    name = ["enabled"],
    havingValue = "true"
)
class VirtualThreadAsyncAutoConfiguration : AsyncConfigurer {

    private val log = LoggerFactory.getLogger(VirtualThreadAsyncAutoConfiguration::class.java)

    /**
     * 创建虚拟线程执行器
     * 
     * 特性：
     * - 每个任务创建一个新的虚拟线程（无界）
     * - 低内存开销
     * - 适合 I/O 密集型任务
     * 
     * @return 虚拟线程异步执行器
     */
    override fun getAsyncExecutor(): AsyncTaskExecutor {
        log.info("========================================")
        log.info("启用虚拟线程模式 (Virtual Threads Mode)")
        log.info("JDK Version: {}", System.getProperty("java.version"))
        log.info("Executor: VirtualThreadPerTaskExecutor")
        log.info("========================================")

        // 创建虚拟线程执行器
        val virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor()

        // 包装为 Spring 的 AsyncTaskExecutor
        return TaskExecutorAdapter(virtualThreadExecutor)
    }

    /**
     * 异步任务异常处理器
     * 
     * @return 异常处理器
     */
    override fun getAsyncUncaughtExceptionHandler(): AsyncUncaughtExceptionHandler {
        return AsyncUncaughtExceptionHandler { ex, method, params ->
            log.error(
                "虚拟线程执行异步任务发生未知异常. Method: {}, Params: {}",
                method.name,
                params,
                ex
            )
        }
    }

    /**
     * 创建虚拟线程执行器 Bean（供手动注入使用）
     * 
     * 注意：如果使用了 unilibs-security，此 Bean 会被 VirtualThreadSecurityConfiguration 覆盖
     * 
     * 使用示例：
     * ```kotlin
     * @Autowired
     * private lateinit var taskExecutor: AsyncTaskExecutor
     * 
     * fun runTask() {
     *     taskExecutor.execute {
     *         // 在虚拟线程中执行
     *     }
     * }
     * ```
     * 
     * @return 虚拟线程执行器
     */
    @Bean(name = ["applicationTaskExecutor", "taskExecutor", "virtualThreadTaskExecutor"])
    fun virtualThreadTaskExecutor(): AsyncTaskExecutor {
        return getAsyncExecutor()
    }
}
