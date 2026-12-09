package tech.zhenbei.unilibs.common.util.system

import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger

/**
 * 线程工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码硬编码了线程优先级为5
 * 2. ❌ DaemonThreadFactory类名拼写有误（threadNo应该是threadNumber）
 * 3. ✅ 改进：提供更灵活的线程创建选项
 * 4. ✅ 改进：使用Kotlin的默认参数，简化API
 * 5. ✅ 改进：提供更多线程池相关的工具方法
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ThreadUtils {

    /**
     * 创建新线程
     * 
     * @param runnable 要执行的任务
     * @param threadName 线程名称
     * @param isDaemon 是否为守护线程
     * @param priority 线程优先级（1-10）
     * @return 创建的线程
     */
    @JvmStatic
    @JvmOverloads
    fun newThread(
        runnable: Runnable,
        threadName: String,
        isDaemon: Boolean = true,
        priority: Int = Thread.NORM_PRIORITY
    ): Thread {
        return Thread(runnable, threadName).apply {
            this.isDaemon = isDaemon
            this.priority = priority.coerceIn(Thread.MIN_PRIORITY, Thread.MAX_PRIORITY)
        }
    }

    /**
     * 创建守护线程
     * 
     * @param runnable 要执行的任务
     * @param threadName 线程名称
     * @return 创建的守护线程
     */
    @JvmStatic
    fun newDaemonThread(runnable: Runnable, threadName: String): Thread {
        return newThread(runnable, threadName, isDaemon = true)
    }

    /**
     * 创建用户线程
     * 
     * @param runnable 要执行的任务
     * @param threadName 线程名称
     * @return 创建的用户线程
     */
    @JvmStatic
    fun newUserThread(runnable: Runnable, threadName: String): Thread {
        return newThread(runnable, threadName, isDaemon = false)
    }

    /**
     * 安全地休眠指定时间
     * 
     * @param millis 休眠时间（毫秒）
     * @return 是否成功休眠（未被中断）
     */
    @JvmStatic
    fun sleep(millis: Long): Boolean {
        return try {
            Thread.sleep(millis)
            true
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
    }

    /**
     * 安全地休眠指定时间
     * 
     * @param millis 休眠时间（毫秒）
     * @param nanos 额外的纳秒时间
     * @return 是否成功休眠（未被中断）
     */
    @JvmStatic
    fun sleep(millis: Long, nanos: Int): Boolean {
        return try {
            Thread.sleep(millis, nanos)
            true
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
    }

    /**
     * 获取当前线程名称
     */
    @JvmStatic
    fun getCurrentThreadName(): String {
        return Thread.currentThread().name
    }

    /**
     * 获取当前线程ID
     */
    @JvmStatic
    fun getCurrentThreadId(): Long {
        return Thread.currentThread().threadId()
    }

    /**
     * 检查当前线程是否被中断
     */
    @JvmStatic
    fun isCurrentThreadInterrupted(): Boolean {
        return Thread.currentThread().isInterrupted
    }

    /**
     * 中断当前线程
     */
    @JvmStatic
    fun interruptCurrentThread() {
        Thread.currentThread().interrupt()
    }

    /**
     * 守护线程工厂
     * 用于创建线程池时指定线程属性
     * 
     * @param poolName 线程池名称
     * @param isDaemon 是否为守护线程
     * @param priority 线程优先级
     */
    class DaemonThreadFactory @JvmOverloads constructor(
        private val poolName: String,
        private val isDaemon: Boolean = true,
        private val priority: Int = Thread.NORM_PRIORITY
    ) : ThreadFactory {

        private val threadNumber = AtomicInteger(1)
        private val namePrefix = "[$poolName-"
        private val nameSuffix = "]"

        override fun newThread(runnable: Runnable): Thread {
            val threadName = namePrefix + threadNumber.getAndIncrement() + nameSuffix
            return ThreadUtils.newThread(runnable, threadName, isDaemon, priority)
        }
    }

    /**
     * 命名线程工厂
     * 简化版的线程工厂，只设置线程名称
     * 
     * @param nameFormat 线程名称格式，使用%d占位符表示线程编号
     */
    class NamedThreadFactory(private val nameFormat: String) : ThreadFactory {
        private val threadNumber = AtomicInteger(1)

        override fun newThread(runnable: Runnable): Thread {
            val threadName = nameFormat.format(threadNumber.getAndIncrement())
            return ThreadUtils.newDaemonThread(runnable, threadName)
        }
    }

    /**
     * 线程构建器
     * 提供流式API创建线程
     */
    class ThreadBuilder(private val runnable: Runnable) {
        private var name: String = "Thread-${System.currentTimeMillis()}"
        private var isDaemon: Boolean = true
        private var priority: Int = Thread.NORM_PRIORITY
        private var uncaughtExceptionHandler: Thread.UncaughtExceptionHandler? = null

        fun name(threadName: String): ThreadBuilder {
            this.name = threadName
            return this
        }

        fun daemon(isDaemon: Boolean = true): ThreadBuilder {
            this.isDaemon = isDaemon
            return this
        }

        fun priority(priority: Int): ThreadBuilder {
            this.priority = priority
            return this
        }

        fun uncaughtExceptionHandler(handler: Thread.UncaughtExceptionHandler): ThreadBuilder {
            this.uncaughtExceptionHandler = handler
            return this
        }

        fun build(): Thread {
            return newThread(runnable, name, isDaemon, priority).apply {
                uncaughtExceptionHandler?.let {
                    setUncaughtExceptionHandler(it)
                }
            }
        }

        fun start(): Thread {
            return build().apply { start() }
        }
    }

    /**
     * 创建线程构建器
     * 
     * @param runnable 要执行的任务
     * @return 线程构建器
     */
    @JvmStatic
    fun builder(runnable: Runnable): ThreadBuilder {
        return ThreadBuilder(runnable)
    }
}
