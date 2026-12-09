package tech.zhenbei.unilibs.job

import com.alibaba.ttl.TransmittableThreadLocal
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.Async
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import tech.zhenbei.unilibs.job.config.AsyncAutoConfiguration
import tech.zhenbei.unilibs.job.config.VirtualThreadAsyncAutoConfiguration
import tech.zhenbei.unilibs.job.core.SchedulerManager
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Task 1（AutoConfiguration 修复）守卫测试：
 *
 * 1. 平台线程模式下 @Async 真实异步（AsyncAutoConfiguration 需带 @EnableAsync）
 * 2. 虚拟线程模式下 @Async 真实异步（VirtualThreadAsyncAutoConfiguration 生效）
 * 3. SchedulerManager 在 Scheduler 缺席时快速失败（显式 IllegalStateException，而非 KotlinNullPointerException）
 *
 * 测试形态照 JobModuleTest：@SpringBootTest(classes=...) + 内嵌 @Configuration
 *
 * @author zhenbei.tech
 * @since 2026-10-10
 */
class AsyncAndSchedulerGuardTest {

    companion object {
        /** 装饰器组合用例的 TTL 上下文标记值 */
        private val ttlMarker = TransmittableThreadLocal<String>()
    }

    /**
     * Scheduler 缺席时必须抛显式 IllegalStateException（消息含「定时任务」），不允许尸块放行到 scheduler!!
     */
    @Test
    fun schedulerManagerWithoutSchedulerFailsFast() {
        val ex = assertThrows<IllegalStateException> {
            SchedulerManager(null).addJob(1L, "h", null, "0 0 3 * * ?", 0, 0)
        }
        assertTrue(ex.message!!.contains("定时任务"), "异常消息须含「定时任务」字样，实际: ${ex.message}")
    }

    /**
     * 平台线程模式（spring.threads.virtual.enabled=false）：
     * AsyncAutoConfiguration 携 @EnableAsync，@Async 方法须在调用线程之外的线程执行
     */
    @Nested
    @SpringBootTest(
        classes = [
            AsyncAutoConfiguration::class,
            AsyncAndSchedulerGuardTest.TestConfiguration::class
        ],
        properties = ["spring.threads.virtual.enabled=false"]
    )
    inner class PlatformMode {

        @Autowired
        private lateinit var asyncProbe: AsyncProbe

        @Test
        fun asyncRunsOnDifferentThreadPlatformMode() {
            val callerThread = Thread.currentThread().name
            val asyncThread = asyncProbe.currentThreadName().get(5, TimeUnit.SECONDS)
            assertNotEquals(callerThread, asyncThread)
        }
    }

    /**
     * 虚拟线程模式（spring.threads.virtual.enabled=true）：
     * VirtualThreadAsyncAutoConfiguration 生效，@Async 方法须在调用线程之外的线程执行
     */
    @Nested
    @SpringBootTest(
        classes = [
            AsyncAutoConfiguration::class,
            VirtualThreadAsyncAutoConfiguration::class,
            AsyncAndSchedulerGuardTest.TestConfiguration::class
        ],
        properties = ["spring.threads.virtual.enabled=true"]
    )
    inner class VirtualThreadMode {

        @Autowired
        private lateinit var asyncProbe: AsyncProbe

        @Test
        fun virtualThreadModeAsyncTakesEffect() {
            val callerThread = Thread.currentThread().name
            val asyncThread = asyncProbe.currentThreadName().get(5, TimeUnit.SECONDS)
            assertNotEquals(callerThread, asyncThread)
        }
    }

    /**
     * 消费者装饰器组合（Task 2 顺手补测，锁住 U1 的反射组合路径）：
     *
     * ThreadPoolTaskExecutor 已带消费者 TaskDecorator 时，BPP 必须「组合」而非「顶掉」——
     * 消费者装饰器被调用、其包装的 Runnable 被执行、TTL 上下文仍透传，三者缺一不可
     */
    @Nested
    @SpringBootTest(
        classes = [
            AsyncAutoConfiguration::class,
            AsyncAndSchedulerGuardTest.DecoratorCompositionConfiguration::class
        ],
        properties = ["spring.threads.virtual.enabled=false"]
    )
    inner class ConsumerDecoratorComposition {

        @Autowired
        private lateinit var composedTaskExecutor: ThreadPoolTaskExecutor

        @Autowired
        private lateinit var decoratorProbe: DecoratorProbe

        @Test
        fun consumerDecoratorComposesWithTtlRatherThanReplaced() {
            ttlMarker.set("marker-value")

            composedTaskExecutor.execute(Runnable {
                decoratorProbe.ttlValueInTask.complete(ttlMarker.get())
            })

            assertEquals(
                "marker-value", decoratorProbe.ttlValueInTask.get(5, TimeUnit.SECONDS),
                "组合后 TTL 上下文仍须从提交线程透传到执行线程"
            )
            assertTrue(
                decoratorProbe.decoratorInvoked.get(),
                "消费者装饰器必须被调用（组合而非顶掉）"
            )
            assertTrue(
                decoratorProbe.consumerWrapExecuted.get(),
                "消费者装饰器包装的 Runnable 必须被执行（语义保留而非丢弃）"
            )
        }
    }

    @Configuration
    class TestConfiguration {

        @Bean
        fun asyncProbe(): AsyncProbe = AsyncProbe()
    }

    /**
     * 异步探针：@Async 方法返回执行线程名，用于断言真实异步
     */
    open class AsyncProbe {

        @Async
        open fun currentThreadName(): CompletableFuture<String> =
            CompletableFuture.completedFuture(Thread.currentThread().name)
    }

    /**
     * 装饰器组合用例配置：模拟下游消费者在 @Bean 方法里给 ThreadPoolTaskExecutor 预设装饰器，
     * 交由 AsyncAutoConfiguration 的 BPP 组合 TTL 装饰器
     */
    @Configuration
    class DecoratorCompositionConfiguration {

        @Bean
        fun decoratorProbe(): DecoratorProbe = DecoratorProbe()

        @Bean
        fun composedTaskExecutor(decoratorProbe: DecoratorProbe): ThreadPoolTaskExecutor {
            val executor = ThreadPoolTaskExecutor()
            executor.setTaskDecorator { runnable ->
                decoratorProbe.decoratorInvoked.set(true)
                Runnable {
                    decoratorProbe.consumerWrapExecuted.set(true)
                    runnable.run()
                }
            }
            return executor
        }
    }

    /**
     * 装饰器组合探针：记录消费者装饰器是否被调用、其包装是否被执行、任务内可见的 TTL 值
     */
    class DecoratorProbe {

        val decoratorInvoked = AtomicBoolean(false)

        val consumerWrapExecuted = AtomicBoolean(false)

        val ttlValueInTask = CompletableFuture<String?>()
    }
}
