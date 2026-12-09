package tech.zhenbei.unilibs.security.config

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.core.task.AsyncTaskExecutor
import org.springframework.core.task.support.TaskExecutorAdapter
import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor
import java.util.concurrent.Executors

/**
 * 虚拟线程 + Spring Security 集成配置
 * 
 * 当启用虚拟线程时，覆盖 unilibs-job 的基础虚拟线程配置，
 * 使用 DelegatingSecurityContextAsyncTaskExecutor 自动传递 SecurityContext
 * 
 * 优先级：
 * - 此配置会覆盖 unilibs-job 中的 VirtualThreadAsyncAutoConfiguration
 * - 确保在有 Security 的场景下，SecurityContext 能正确传递
 * 
 * 启用方式：在 application.yml 中设置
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
@ConditionalOnProperty(
    prefix = "spring.threads.virtual",
    name = ["enabled"],
    havingValue = "true"
)
class VirtualThreadSecurityConfiguration {

    /**
     * 创建虚拟线程执行器，并包装为支持 SecurityContext 传递的执行器
     * 
     * 此 Bean 会覆盖 unilibs-job 中的同名 Bean，确保在有 Security 的场景下
     * SecurityContext 能够正确传递到虚拟线程中
     * 
     * @return 支持 SecurityContext 传递的虚拟线程执行器
     */
    @Bean(name = ["applicationTaskExecutor", "taskExecutor", "virtualThreadTaskExecutor"])
    fun virtualThreadTaskExecutor(): AsyncTaskExecutor {
        // 创建虚拟线程执行器
        val virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor()

        // 包装为 Spring 的 AsyncTaskExecutor
        val taskExecutor = TaskExecutorAdapter(virtualThreadExecutor)

        // 使用 Spring Security 的委托执行器，自动传递 SecurityContext
        return DelegatingSecurityContextAsyncTaskExecutor(taskExecutor)
    }
}
