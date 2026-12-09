package tech.zhenbei.unilibs.redis.util

import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.StringRedisTemplate
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * StringRedisTemplate 工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class StringRedisTemplateUtils(private val redisTemplate: StringRedisTemplate) {

    companion object {
        private val log = LoggerFactory.getLogger(StringRedisTemplateUtils::class.java)

        private const val DEFAULT_SINGLE_EXPIRE_TIME = 0
        private const val WAITING_DURATION = 300L
        const val SLEEP_FRAGMENT = 10L
    }

    // ----------------------------- boundValueOps ----------------------------- //

    fun expire(key: String, time: Long, type: TimeUnit): Boolean? =
        redisTemplate.boundValueOps(key).expire(timeoutDuration(time, type))

    fun getExpire(key: String): Long? =
        redisTemplate.boundValueOps(key).expire

    fun persist(key: String): Boolean? =
        redisTemplate.boundValueOps(key).persist()

    fun rename(key: String, newKey: String) {
        redisTemplate.boundValueOps(key).rename(newKey)
    }

    // ================================ common ================================ //

    fun delete(key: String): Boolean? = redisTemplate.delete(key)

    // ================================ ValueOperations ================================ //

    fun get(key: String): String? = redisTemplate.opsForValue().get(key)

    fun set(key: String, value: String) {
        redisTemplate.opsForValue().set(key, value)
    }

    fun setForTimeMilsec(key: String, value: String, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.MILLISECONDS))
    }

    fun setForTimeSec(key: String, value: String, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.SECONDS))
    }

    fun setForTimeMin(key: String, value: String, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.MINUTES))
    }

    fun setForTimeDay(key: String, value: String, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.DAYS))
    }

    fun setForTimeCustom(key: String, value: String, time: Long, type: TimeUnit) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, type))
    }

    fun setIfAbsent(key: String, value: String): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value)

    fun setIfAbsentForTimeMS(key: String, value: String, time: Long): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, TimeUnit.MILLISECONDS))

    fun setIfAbsentForTimeSEC(key: String, value: String, time: Long): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, TimeUnit.SECONDS))

    fun setIfAbsentForTimeMIN(key: String, value: String, time: Long): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, TimeUnit.MINUTES))

    fun setIfAbsentForTimeCustom(key: String, value: String, time: Long, type: TimeUnit): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, type))

    fun multiSet(keyAndValue: Map<String, String>) {
        redisTemplate.opsForValue().multiSet(keyAndValue)
    }

    fun multiSetIfAbsent(keyAndValue: Map<String, String>): Boolean? =
        redisTemplate.opsForValue().multiSetIfAbsent(keyAndValue)

    fun getAndSet(key: String, value: String): String? =
        redisTemplate.opsForValue().getAndSet(key, value)

    fun increment(key: String): Long? = redisTemplate.opsForValue().increment(key)

    fun increment(key: String, number: Long): Long? =
        redisTemplate.opsForValue().increment(key, number)

    fun increment(key: String, number: Double): Double? =
        redisTemplate.opsForValue().increment(key, number)

    fun decrement(key: String): Long? = redisTemplate.opsForValue().decrement(key)

    fun decrement(key: String, number: Long): Long? =
        redisTemplate.opsForValue().decrement(key, number)

    // ================================ lock ================================ //

    fun unlock(key: String) {
        delete(key)
        log.info("释放锁lock, key:[{}]", key)
    }

    fun isLock(key: String): Boolean = isLockUntil(key, 0L, TimeUnit.SECONDS)

    fun isLockUntil(key: String, timeout: Long, unit: TimeUnit?): Boolean {
        return try {
            log.info("lock key:[{}]", key)
            val nano = System.nanoTime()

            do {
                val result = get(key)
                log.info("lock value:[{}]", result)

                // 使用 Kotlin 标准库函数替代 StringUtils.isBlank
                if (result.isNullOrBlank()) {
                    return false
                }

                if (timeout == 0L) {
                    break
                }

                Thread.sleep(WAITING_DURATION)
            } while (unit != null && System.nanoTime() - nano < unit.toNanos(timeout))

            true
        } catch (e: InterruptedException) {
            log.error(e.message, e)
            true
        }
    }

    // ================================ 锁 ================================ //

    fun tryLock(key: String): Boolean = tryLock(key, 0L)

    fun tryLock(key: String, expireTime: Long): Boolean =
        tryLockUntil(key, 0L, TimeUnit.SECONDS, expireTime)

    fun tryLockUntil(key: String, timeout: Long, unit: TimeUnit): Boolean =
        tryLockUntil(key, timeout, unit, 0L)

    fun tryLockUntil(key: String, timeout: Long, unit: TimeUnit, expireTime: Long): Boolean {
        return try {
            val nano = System.nanoTime()

            do {
                log.info("try lock key: [{}]", key)

                val currentTimeMillis = Instant.now().toEpochMilli()
                val lockValue = if (expireTime > 0L) {
                    currentTimeMillis + unit.toMillis(expireTime)
                } else {
                    0L
                }

                val setNxStatus = setIfAbsent(key, lockValue.toString())

                if (setNxStatus == true) {
                    if (expireTime > 0L) {
                        expire(key, expireTime, unit)
                    }

                    log.info("获取锁, key:[{}], expire in {} seconds.", key, expireTime)
                    return true
                }

                val lockValueStr = get(key)

                if (lockValueStr != null) {
                    val oldLockValue = lockValueStr.toLongOrNull() ?: 0L

                    if (expireTime > 0L && (oldLockValue == 0L || lockValue < oldLockValue)) {
                        set(key, lockValue.toString())
                        expire(key, expireTime, unit)

                        log.info(
                            "新加锁的过期时间比原来锁的过期时间短,获取锁成功,且更新过期时间, key:[{}], expire in {} seconds.",
                            key,
                            expireTime
                        )
                        return true
                    }
                }

                log.info("已被其他用户锁住key:[{}],锁住时间:{}秒", key, getExpire(key))

                if (timeout == 0L) {
                    break
                }

                Thread.sleep(SLEEP_FRAGMENT)
            } while (System.nanoTime() - nano < unit.toNanos(timeout))

            false
        } catch (e: InterruptedException) {
            log.error(e.message, e)
            false
        }
    }

    /**
     * 公开底层 StringRedisTemplate 引用，便于外部直接使用原生 API。
     */
    fun getRedisTemplate(): StringRedisTemplate = this.redisTemplate

    private fun timeoutDuration(time: Long, unit: TimeUnit): Duration =
        Duration.of(time, unit.toChronoUnit())
}
