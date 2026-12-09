package tech.zhenbei.unilibs.redis.util

import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.core.ZSetOperations.TypedTuple
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * RedisTemplate 工具类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class RedisTemplateUtils(val redisTemplate: RedisTemplate<String, Any>) {

    companion object {
        private val log = LoggerFactory.getLogger(RedisTemplateUtils::class.java)

        private const val DEFAULT_SINGLE_EXPIRE_TIME = 0
        private const val WAITING_DURATION = 300
        const val SLEEP_FRAGMENT = 10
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

    fun get(key: String): Any? = redisTemplate.opsForValue().get(key)

    fun set(key: String, value: Any) {
        redisTemplate.opsForValue().set(key, value)
    }

    fun setForTimeMilsec(key: String, value: Any, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.MILLISECONDS))
    }

    fun setForTimeSec(key: String, value: Any, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.SECONDS))
    }

    fun setForTimeMin(key: String, value: Any, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.MINUTES))
    }

    fun setForTimeDay(key: String, value: Any, time: Long) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, TimeUnit.DAYS))
    }

    fun setForTimeCustom(key: String, value: Any, time: Long, type: TimeUnit) {
        redisTemplate.opsForValue().set(key, value, timeoutDuration(time, type))
    }

    fun setIfAbsent(key: String, value: Any): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value)

    fun setIfAbsentForTimeMS(key: String, value: Any, time: Long): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, TimeUnit.MILLISECONDS))

    fun setIfAbsentForTimeSEC(key: String, value: Any, time: Long): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, TimeUnit.SECONDS))

    fun setIfAbsentForTimeMIN(key: String, value: Any, time: Long): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, TimeUnit.MINUTES))

    fun setIfAbsentForTimeCustom(key: String, value: Any, time: Long, type: TimeUnit): Boolean? =
        redisTemplate.opsForValue().setIfAbsent(key, value, timeoutDuration(time, type))

    fun multiSet(keyAndValue: Map<String, Any>) {
        redisTemplate.opsForValue().multiSet(keyAndValue)
    }

    fun multiSetIfAbsent(keyAndValue: Map<String, Any>): Boolean? =
        redisTemplate.opsForValue().multiSetIfAbsent(keyAndValue)

    fun getAndSet(key: String, value: Any): String? =
        redisTemplate.opsForValue().getAndSet(key, value)?.toString()

    fun increment(key: String): Long? = redisTemplate.opsForValue().increment(key)

    fun increment(key: String, number: Long): Long? =
        redisTemplate.opsForValue().increment(key, number)

    fun increment(key: String, number: Double): Double? =
        redisTemplate.opsForValue().increment(key, number)

    fun decrement(key: String): Long? = redisTemplate.opsForValue().decrement(key)

    fun decrement(key: String, number: Long): Long? =
        redisTemplate.opsForValue().decrement(key, number)

    // ================================ HashOperations ================================ //

    fun hashGet(key: String, hashKey: String): Any? =
        redisTemplate.opsForHash<String, Any>().get(key, hashKey)

    @Suppress("UNCHECKED_CAST")
    fun hashGetEntries(key: String): Map<Any, Any> =
    // For Java interop, many existing code expects Map<Object, Object>
        // Redis hash keys are Strings; casting to Map<Any, Any> keeps compatibility
        redisTemplate.opsForHash<String, Any>().entries(key) as Map<Any, Any>

    fun hashPut(key: String, hashKey: String, value: Any) {
        redisTemplate.opsForHash<String, Any>().put(key, hashKey, value)
    }

    fun hashPutAll(key: String, map: Map<String, String>) {
        redisTemplate.opsForHash<String, String>().putAll(key, map)
    }

    fun hashPutIfAbsent(key: String, hashKey: String, value: Any): Boolean =
        redisTemplate.opsForHash<String, Any>().putIfAbsent(key, hashKey, value)

    fun hashDelete(key: String, vararg hashKeys: String): Long =
        redisTemplate.opsForHash<String, Any>().delete(key, *hashKeys)

    fun hashIncrement(key: String, hashKey: String, number: Long): Long =
        redisTemplate.opsForHash<String, Any>().increment(key, hashKey, number)

    fun hashIncrement(key: String, hashKey: String, number: Double): Double =
        redisTemplate.opsForHash<String, Any>().increment(key, hashKey, number)

    fun hashHasKey(key: String, hashKey: String): Boolean =
        redisTemplate.opsForHash<String, Any>().hasKey(key, hashKey)

    @Suppress("UNCHECKED_CAST")
    fun hashKeys(key: String): Set<Any> =
        // Java 侧常用 Map<Object, Object>/Set<Object>，这里保持兼容
        redisTemplate.opsForHash<String, Any>().keys(key) as Set<Any>

    fun hashSize(key: String): Long =
        redisTemplate.opsForHash<String, Any>().size(key)

    fun hashValues(key: String): List<Any> =
        redisTemplate.opsForHash<String, Any>().values(key)

    // ================================ ListOperations ================================ //

    fun listLeftPush(key: String, value: Any): Long? =
        redisTemplate.opsForList().leftPush(key, value)

    fun listLeftPushAll(key: String, vararg values: Any): Long? =
        redisTemplate.opsForList().leftPushAll(key, *values)

    fun listLeftPushIfPresent(key: String, value: Any): Long? =
        redisTemplate.opsForList().leftPushIfPresent(key, value)

    fun listRightPush(key: String, value: Any): Long? =
        redisTemplate.opsForList().rightPush(key, value)

    fun listRightPushAll(key: String, vararg values: Any): Long? =
        redisTemplate.opsForList().rightPushAll(key, *values)

    fun listRightPushIfPresent(key: String, value: Any): Long? =
        redisTemplate.opsForList().rightPushIfPresent(key, value)

    fun listLeftPop(key: String): Any? =
        redisTemplate.opsForList().leftPop(key)

    fun listLeftPop(key: String, timeout: Long, unit: TimeUnit): Any? =
        redisTemplate.opsForList().leftPop(key, timeoutDuration(timeout, unit))

    fun listRightPop(key: String): Any? =
        redisTemplate.opsForList().rightPop(key)

    fun listRightPop(key: String, timeout: Long, unit: TimeUnit): Any? =
        redisTemplate.opsForList().rightPop(key, timeoutDuration(timeout, unit))

    /**
     * RPOPLPUSH: 从 source 列表尾部弹出一个元素并推入到 dest 列表头部，返回该元素
     */
    fun listRightPopAndLeftPush(sourceKey: String, destKey: String): Any? {
        return try {
            redisTemplate.opsForList().rightPopAndLeftPush(sourceKey, destKey)
        } catch (ex: Exception) {
            log.warn(
                "Redis listRightPopAndLeftPush failed: sourceKey={}, destKey={}, err={}",
                sourceKey,
                destKey,
                ex.message
            )
            null
        }
    }

    fun listIndex(key: String, index: Long): Any? =
        redisTemplate.opsForList().index(key, index)

    fun listSize(key: String): Long? =
        redisTemplate.opsForList().size(key)

    fun listRange(key: String, start: Long, end: Long): List<Any>? =
        redisTemplate.opsForList().range(key, start, end)

    fun listRemove(key: String, count: Long, value: Any): Long? =
        redisTemplate.opsForList().remove(key, count, value)

    fun listTrim(key: String, start: Long, end: Long) {
        redisTemplate.opsForList().trim(key, start, end)
    }

    // ================================ SetOperations ================================ //

    fun vsetMembers(key: String): Set<Any>? =
        redisTemplate.opsForSet().members(key)

    fun vsetIsMember(key: String, value: Any): Boolean? =
        redisTemplate.opsForSet().isMember(key, value)

    fun vsetAdd(key: String, vararg values: String): Long? =
        redisTemplate.opsForSet().add(key, *values)

    @JvmName("vsetAddObjects")
    fun vsetAdd(key: String, vararg values: Any): Long? =
        redisTemplate.opsForSet().add(key, *values)

    fun vsetAdd(key: String, value: Any): Long? =
        redisTemplate.opsForSet().add(key, value)

    fun vsetAdd(key: String, value: Any, score: Double): Boolean? =
        redisTemplate.opsForZSet().add(key, value, score)

    fun vsetSize(key: String): Long? =
        redisTemplate.opsForSet().size(key)

    fun vsetPop(key: String): Any? =
        redisTemplate.opsForSet().pop(key)

    fun vsetRemove(key: String, vararg values: Any): Long? =
        redisTemplate.opsForSet().remove(key, *values)

    fun vsetMove(key: String, value: Any, destKey: String): Boolean? =
        redisTemplate.opsForSet().move(key, value, destKey)

    fun vsetBatchAdd(
        key: String,
        tuples: Set<org.springframework.data.redis.core.ZSetOperations.TypedTuple<Any>>
    ): Long? =
        redisTemplate.opsForZSet().add(key, tuples)

    fun vsetDifference(key: String, otherKey: String): Set<Any>? =
        redisTemplate.opsForSet().difference(key, otherKey)

    fun vsetRandomMember(key: String): Any? =
        redisTemplate.opsForSet().randomMember(key)

    fun vsetRandomMember(key: String, count: Long): List<Any>? =
        redisTemplate.opsForSet().randomMembers(key, count)

    fun vsetDistinctRandomMembers(key: String, count: Long): Set<Any>? =
        redisTemplate.opsForSet().distinctRandomMembers(key, count)

    fun vsetUnion(key: String, otherKey: String): Set<Any>? =
        redisTemplate.opsForSet().union(key, otherKey)

    // ================================ ZSetOperations ================================ //

    fun zsetAdd(key: String, value: Any, score: Double): Boolean? =
        redisTemplate.opsForZSet().add(key, value, score)

    fun zsetAdd(key: String, tuples: Set<TypedTuple<Any>>): Long? =
        redisTemplate.opsForZSet().add(key, tuples)

    fun zsetRemove(key: String, vararg values: Any): Long? =
        redisTemplate.opsForZSet().remove(key, *values)

    fun zsetIncrementScore(key: String, value: Any, delta: Double): Double? =
        redisTemplate.opsForZSet().incrementScore(key, value, delta)

    fun zsetRank(key: String, value: Any): Long? =
        redisTemplate.opsForZSet().rank(key, value)

    fun zsetReverseRank(key: String, value: Any): Long? =
        redisTemplate.opsForZSet().reverseRank(key, value)

    fun zsetRange(key: String, start: Long, end: Long): Set<Any>? =
        redisTemplate.opsForZSet().range(key, start, end)

    fun zsetRangeWithScores(key: String, start: Long, end: Long): Set<TypedTuple<Any>>? =
        redisTemplate.opsForZSet().rangeWithScores(key, start, end)

    fun zsetRangeByScore(key: String, min: Double, max: Double): Set<Any>? =
        redisTemplate.opsForZSet().rangeByScore(key, min, max)

    fun zsetRangeByScoreWithScores(key: String, min: Double, max: Double): Set<TypedTuple<Any>>? =
        redisTemplate.opsForZSet().rangeByScoreWithScores(key, min, max)

    fun zsetReverseRange(key: String, start: Long, end: Long): Set<Any>? =
        redisTemplate.opsForZSet().reverseRange(key, start, end)

    fun zsetReverseRangeWithScores(key: String, start: Long, end: Long): Set<TypedTuple<Any>>? =
        redisTemplate.opsForZSet().reverseRangeWithScores(key, start, end)

    fun zsetCard(key: String): Long? =
        redisTemplate.opsForZSet().zCard(key)

    fun zsetScore(key: String, value: Any): Double? =
        redisTemplate.opsForZSet().score(key, value)

    fun zsetCount(key: String, min: Double, max: Double): Long? =
        redisTemplate.opsForZSet().count(key, min, max)

    fun zsetRemoveRange(key: String, start: Long, end: Long): Long? =
        redisTemplate.opsForZSet().removeRange(key, start, end)

    fun zsetRemoveRangeByScore(key: String, min: Double, max: Double): Long? =
        redisTemplate.opsForZSet().removeRangeByScore(key, min, max)

    fun zsetUnionAndStore(key: String, otherKey: String, destKey: String): Long? =
        redisTemplate.opsForZSet().unionAndStore(key, otherKey, destKey)

    fun zsetUnionAndStore(key: String, otherKeys: Collection<String>, destKey: String): Long? =
        redisTemplate.opsForZSet().unionAndStore(key, otherKeys, destKey)

    fun zsetIntersectAndStore(key: String, otherKey: String, destKey: String): Long? =
        redisTemplate.opsForZSet().intersectAndStore(key, otherKey, destKey)

    fun zsetIntersectAndStore(key: String, otherKeys: Collection<String>, destKey: String): Long? =
        redisTemplate.opsForZSet().intersectAndStore(key, otherKeys, destKey)

    // ================================ pub/sub ================================ //

    fun convertAndSend(channel: String, message: Any) {
        redisTemplate.convertAndSend(channel, message)
    }

    private fun timeoutDuration(time: Long, unit: TimeUnit): Duration =
        Duration.of(time, unit.toChronoUnit())
}
