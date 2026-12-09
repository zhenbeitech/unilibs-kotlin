package tech.zhenbei.unilibs.ai.provider

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

import java.util.concurrent.atomic.AtomicLong

class TokenBucketRateLimiterTest {

    /** 可手动推进的纳秒时钟（零 sleep 测试） */
    private class FakeClock {
        private val nanos = AtomicLong(0)
        val read: () -> Long = nanos::get
        fun advanceMillis(ms: Long) {
            nanos.addAndGet(ms * 1_000_000)
        }
    }

    @Test
    fun `rejects non-positive rate`() {
        assertThrows(IllegalArgumentException::class.java) { TokenBucketRateLimiter(0) }
        assertThrows(IllegalArgumentException::class.java) { TokenBucketRateLimiter(-1) }
    }

    @Test
    fun `allows burst up to capacity then blocks without refill`() {
        val clock = FakeClock()
        val limiter = TokenBucketRateLimiter(requestsPerMinute = 3, nanoClock = clock.read)

        // 容量 3：立即放行 3 次
        repeat(3) { limiter.acquire() }

        // 时间不走，第 4 次应阻塞——用独立线程验证不会立即返回
        val returned = java.util.concurrent.atomic.AtomicBoolean(false)
        val thread = Thread { limiter.acquire(); returned.set(true) }
        thread.start()
        Thread.sleep(50)
        assertEquals(false, returned.get())
        thread.interrupt()
        thread.join(1000)
    }

    @Test
    fun `refills continuously at rpm rate`() {
        val clock = FakeClock()
        // rpm=60 → 每秒回填 1 个令牌（容量 60 一次性放行后需按秒等待）
        val limiter = TokenBucketRateLimiter(requestsPerMinute = 60, nanoClock = clock.read)

        repeat(60) { limiter.acquire() } // 排空容量

        // 时钟不走：第 61 次应阻塞等待回填（线程验证，不占住主线程）
        val returned = java.util.concurrent.atomic.AtomicBoolean(false)
        val thread = Thread { limiter.acquire(); returned.set(true) }
        thread.start()
        Thread.sleep(50)
        assertEquals(false, returned.get())

        clock.advanceMillis(2000) // 回填 2 个
        thread.join(3000) // park 按真实时间醒来（≤1s），给足唤醒窗口
        assertEquals(true, returned.get())
        limiter.acquire() // 第二个回填令牌
    }

    @Test
    fun `acquire eventually returns after sufficient refill time`() {
        val clock = FakeClock()
        val limiter = TokenBucketRateLimiter(requestsPerMinute = 60, nanoClock = clock.read)

        repeat(60) { limiter.acquire() } // 排空

        val returned = java.util.concurrent.atomic.AtomicBoolean(false)
        val thread = Thread {
            limiter.acquire()
            returned.set(true)
        }
        thread.start()
        Thread.sleep(20) // 毫秒级回填不足一个令牌——仍在等待
        assertEquals(false, returned.get())
        clock.advanceMillis(1_000) // 回填 1 个 → acquire 应放行
        thread.join(3000)
        assertEquals(true, returned.get())
    }
}
