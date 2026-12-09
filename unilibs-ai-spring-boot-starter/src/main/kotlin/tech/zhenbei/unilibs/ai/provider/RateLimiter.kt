package tech.zhenbei.unilibs.ai.provider

import java.util.concurrent.locks.LockSupport
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * 进程内限流端口（设计 §12.2）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
interface RateLimiter {

    /** 阻塞直至获得一个许可 */
    fun acquire()
}

/**
 * 令牌桶：容量 = requestsPerMinute，按毫秒连续回填。进程内单实例——多实例部署时
 * 消费方按实例数自行折算 rpm 配置（README 明示，框架不做分布式限流）。
 *
 * <p>时钟可注入（纳秒），测试零 sleep。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class TokenBucketRateLimiter(
    requestsPerMinute: Long,
    private val nanoClock: () -> Long = System::nanoTime
) : RateLimiter {

    private val capacity: Long
    private val refillPerNanos: Double
    private var tokens: Double
    private var lastRefillNanos: Long = nanoClock()
    private val lock = ReentrantLock()

    init {
        require(requestsPerMinute > 0) { "requestsPerMinute must be > 0 (got $requestsPerMinute)" }
        this.capacity = requestsPerMinute
        this.refillPerNanos = requestsPerMinute.toDouble() / NANOS_PER_MINUTE
        this.tokens = capacity.toDouble()
    }

    override fun acquire() {
        while (true) {
            val waitNanos = lock.withLock {
                refill()
                if (tokens >= 1.0) {
                    tokens -= 1.0
                    return
                }
                // 令牌距离 1.0 还差的量 → 需等待的纳秒数（至少 1ms 防止自旋）
                ((1.0 - tokens) / refillPerNanos).toLong().coerceAtLeast(MIN_WAIT_NANOS)
            }
            val deadline = nanoClock() + waitNanos
            var remaining = deadline - nanoClock()
            while (remaining > 0) {
                LockSupport.parkNanos(remaining)
                if (Thread.currentThread().isInterrupted) {
                    // parkNanos 不抛中断异常——主动检测避免中断后自旋；上抛由调用方分类处理
                    throw IllegalStateException("interrupted while waiting for rate limiter permit")
                }
                remaining = deadline - nanoClock()
            }
        }
    }

    private fun refill() {
        val now = nanoClock()
        val elapsed = now - lastRefillNanos
        if (elapsed > 0) {
            tokens = minOf(capacity.toDouble(), tokens + elapsed * refillPerNanos)
            lastRefillNanos = now
        }
    }

    private companion object {
        const val NANOS_PER_MINUTE = 60_000_000_000.0
        const val MIN_WAIT_NANOS = 1_000_000L // 1ms
    }
}
