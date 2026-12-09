package tech.zhenbei.unilibs.logger.monitoring

import cn.hutool.v7.core.cache.CacheUtil
import cn.hutool.v7.core.cache.impl.LRUCache
import org.aspectj.lang.JoinPoint
import org.aspectj.lang.reflect.MethodSignature
import org.slf4j.LoggerFactory
import java.io.Serializable
import java.lang.reflect.Method
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * MethodStatisticsRecorder - 方法执行统计记录器
 *
 * 配合 AOP 切面使用，统计方法执行时间、调用次数、异常次数等信息。
 * 本类持有 LRU 缓存与 ThreadLocal 计时上下文，属于运行态组件，不是无状态工具类。
 *
 * 用法：在切面的 `@Before` / `@After` / `@AfterThrowing` 中分别调用
 * [before] / [after] / [afterThrowing]。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object MethodStatisticsRecorder {

    private val log = LoggerFactory.getLogger(MethodStatisticsRecorder::class.java)

    @JvmField
    val LRU_CACHE: LRUCache<String, MethodStatistics> = CacheUtil.newLRUCache(10000)

    private val threadLocal = ThreadLocal<MutableMap<String, Long>>()

    /**
     * 方法执行前的统计
     */
    @JvmStatic
    fun before(joinPoint: JoinPoint) {
        val name = getName(joinPoint)
        var map = threadLocal.get()
        if (map == null) {
            map = ConcurrentHashMap()
            threadLocal.set(map)
        }

        if (map[name] == null) {
            map[name] = Instant.now().toEpochMilli()
        }
    }

    /**
     * 方法执行后的统计
     */
    @JvmStatic
    fun after(joinPoint: JoinPoint) {
        record(joinPoint, null)
    }

    /**
     * 方法抛出异常后的统计
     */
    @JvmStatic
    fun afterThrowing(point: JoinPoint, exception: Exception) {
        record(point, exception)
    }

    /**
     * 记录方法执行耗时与异常
     */
    private fun record(point: JoinPoint, e: Exception?) {
        val name = getName(point)
        val map = threadLocal.get()

        if (map != null) {
            val lastTime = map[name]
            if (lastTime != null) {
                val takeTime = Instant.now().toEpochMilli() - lastTime
                map.remove(name)

                // 如果 map 为空，清理 ThreadLocal 以防止内存泄漏
                if (map.isEmpty()) {
                    threadLocal.remove()
                }

                getMethod(name).setData(takeTime, e)
            }
        }
    }

    /**
     * 获取或创建方法统计信息
     */
    private fun getMethod(name: String): MethodStatistics {
        return synchronized(name.intern()) {
            var info = LRU_CACHE.get(name)
            if (info == null) {
                info = MethodStatistics(name)
                LRU_CACHE.put(name, info)
            }
            info
        }
    }

    /**
     * 获取方法唯一名称
     */
    private fun getName(point: JoinPoint): String {
        val methodSignature = point.signature as MethodSignature
        val method: Method = methodSignature.method
        return "${point.target.javaClass.name}.${method.name}"
    }

    /**
     * 清理当前线程的统计信息（手动调用以防止内存泄漏）
     */
    @JvmStatic
    fun clearCurrentThreadData() {
        threadLocal.remove()
    }

    /**
     * 获取所有方法统计信息
     */
    @JvmStatic
    fun getAllMethodStatistics(): Map<String, MethodStatistics> {
        val result = mutableMapOf<String, MethodStatistics>()
        try {
            // LRU_CACHE 不暴露迭代器，反射读取内部 map
            val mapField = LRU_CACHE.javaClass.getDeclaredField("map")
            mapField.isAccessible = true
            val internalMap = mapField.get(LRU_CACHE) as? Map<*, *>
            if (internalMap != null) {
                for ((key, value) in internalMap) {
                    if (key is String && value is MethodStatistics) {
                        result[key] = value
                    }
                }
            }
        } catch (e: Exception) {
            log.warn("获取统计信息失败: {}", e.message)
        }
        return result
    }

    /**
     * 清理所有统计信息
     */
    @JvmStatic
    fun clearAllStatistics() {
        LRU_CACHE.clear()
    }

    /**
     * 方法统计信息
     *
     * 异常列表限制最多 100 条，防止无限增长。
     */
    class MethodStatistics(val name: String) : Serializable {

        val callTotals = AtomicLong(0L)
        val maxTime = AtomicLong(0L)
        val minTime = AtomicLong(0L)
        val totalTime = AtomicLong(0L)
        val exceptionCount = AtomicLong(0L)

        private val maxExceptionListSize = 100
        private val exceptionList = mutableListOf<Exception>()

        /**
         * 累加一次方法执行的统计数据
         */
        @Synchronized
        fun setData(takeTime: Long, e: Exception?) {
            callTotals.incrementAndGet()

            if (maxTime.get() < takeTime) {
                maxTime.set(takeTime)
            }

            if (minTime.get() == 0L || minTime.get() > takeTime) {
                minTime.set(takeTime)
            }

            totalTime.addAndGet(takeTime)

            if (e != null) {
                exceptionCount.incrementAndGet()

                // 限制异常列表大小
                if (exceptionList.size >= maxExceptionListSize) {
                    exceptionList.removeAt(0) // 移除最老的异常
                }
                exceptionList.add(e)
            }
        }

        /**
         * 获取平均执行时间
         */
        fun getAverageTime(): Double {
            val calls = callTotals.get()
            return if (calls > 0) {
                totalTime.get().toDouble() / calls
            } else {
                0.0
            }
        }

        /**
         * 获取异常列表的副本（线程安全）
         */
        @Synchronized
        fun getExceptionList(): List<Exception> {
            return ArrayList(exceptionList)
        }

        /**
         * 获取统计摘要
         */
        fun getSummary(): String {
            return "MethodStatistics(name='$name', " +
                    "callTotals=${callTotals.get()}, " +
                    "maxTime=${maxTime.get()}ms, " +
                    "minTime=${minTime.get()}ms, " +
                    "avgTime=${"%.2f".format(getAverageTime())}ms, " +
                    "totalTime=${totalTime.get()}ms, " +
                    "exceptionCount=${exceptionCount.get()})"
        }

        override fun toString(): String = getSummary()
    }
}
