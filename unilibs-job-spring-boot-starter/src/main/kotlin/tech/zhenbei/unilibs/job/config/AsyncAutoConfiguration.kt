package tech.zhenbei.unilibs.job.config

import com.alibaba.ttl.TtlRunnable
import org.springframework.beans.BeansException
import org.springframework.beans.factory.config.BeanPostProcessor
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.core.task.TaskDecorator
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor

/**
 * 异步任务自动配置（传统线程池模式）
 *
 * 仅在非虚拟线程模式下启用，为 ThreadPoolTaskExecutor 添加 TransmittableThreadLocal 支持
 *
 * 注意：
 * - 虚拟线程模式：由 VirtualThreadAsyncAutoConfiguration 提供
 * - 传统模式：使用 TransmittableThreadLocal 装饰器传递上下文
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
@EnableAsync
class AsyncAutoConfiguration {

    /**
     * 为 ThreadPoolTaskExecutor 添加 TransmittableThreadLocal 支持
     *
     * 仅在非虚拟线程模式下启用
     * 虚拟线程模式下，使用 Spring Security 的 DelegatingSecurityContextAsyncTaskExecutor
     */
    @Bean
    @ConditionalOnProperty(
        prefix = "spring.threads.virtual",
        name = ["enabled"],
        havingValue = "false",
        matchIfMissing = true
    )
    fun threadPoolTaskExecutorBeanPostProcessor(): BeanPostProcessor {
        return object : BeanPostProcessor {

            @Throws(BeansException::class)
            override fun postProcessBeforeInitialization(bean: Any, beanName: String): Any {
                if (bean !is ThreadPoolTaskExecutor) {
                    return bean
                }

                // 修改提交的任务，接入 TransmittableThreadLocal；
                // 若消费者已设置装饰器，则组合而非顶掉：先 TTL 包装再交原装饰器（外层再补一层 TTL 兜底），
                // 保住消费者装饰器的语义
                val originalDecorator = readTaskDecorator(bean)
                if (originalDecorator == null) {
                    bean.setTaskDecorator { runnable -> TtlRunnable.get(runnable) ?: runnable }
                } else {
                    bean.setTaskDecorator { runnable ->
                        val ttlWrapped = TtlRunnable.get(runnable) ?: runnable
                        TtlRunnable.get(originalDecorator.decorate(ttlWrapped)) ?: ttlWrapped
                    }
                }

                return bean
            }
        }
    }

    /**
     * 读取 executor 上消费者已设置的装饰器
     *
     * ThreadPoolTaskExecutor 未公开 getter（仅 setter），经反射读取私有字段；
     * 读取失败按「无既有装饰器」处理，维持原有行为
     */
    private fun readTaskDecorator(executor: ThreadPoolTaskExecutor): TaskDecorator? = runCatching {
        val field = ThreadPoolTaskExecutor::class.java.getDeclaredField("taskDecorator")
        field.isAccessible = true
        field.get(executor) as? TaskDecorator
    }.getOrNull()
}
