package tech.zhenbei.unilibs.redis.examples

import org.redisson.api.RedissonClient
import org.springframework.cache.annotation.Cacheable
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import tech.zhenbei.unilibs.redis.util.RedisTemplateUtils
import tech.zhenbei.unilibs.redis.util.StringRedisTemplateUtils
import tech.zhenbei.unilibs.redis.util.RedisScanUtils
import tech.zhenbei.unilibs.redis.util.RedissonUtils
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * Redis 使用示例集合
 */

// ============================================
// 示例 1: 基础 RedisTemplate 使用
// ============================================

@Service
class BasicRedisService(
    private val redisTemplate: RedisTemplate<String, Any>
) {

    /**
     * 简单的字符串操作
     */
    fun stringOperations() {
        // 设置值
        redisTemplate.opsForValue().set("user:1:name", "张三")

        // 设置值，带过期时间
        redisTemplate.opsForValue().set("user:1:session", "token123", Duration.ofHours(1))

        // 获取值
        val name = redisTemplate.opsForValue().get("user:1:name")

        // 递增
        redisTemplate.opsForValue().increment("user:1:visit_count")

        // 删除
        redisTemplate.delete("user:1:session")
    }

    /**
     * Hash 操作
     */
    fun hashOperations() {
        val userKey = "user:1"

        // 设置 Hash 字段
        redisTemplate.opsForHash<String, Any>().put(userKey, "name", "张三")
        redisTemplate.opsForHash<String, Any>().put(userKey, "age", 25)

        // 批量设置
        val userMap = mapOf(
            "name" to "李四",
            "age" to 30,
            "city" to "北京"
        )
        redisTemplate.opsForHash<String, Any>().putAll(userKey, userMap)

        // 获取字段值
        val name = redisTemplate.opsForHash<String, Any>().get(userKey, "name")

        // 获取所有字段
        val allFields = redisTemplate.opsForHash<String, Any>().entries(userKey)

        // 删除字段
        redisTemplate.opsForHash<Any, Any>().delete(userKey, "city")
    }

    /**
     * List 操作
     */
    fun listOperations() {
        val queueKey = "message:queue"

        // 左侧推入（头部插入）
        redisTemplate.opsForList().leftPush(queueKey, "message1")

        // 右侧推入（尾部插入）
        redisTemplate.opsForList().rightPush(queueKey, "message2")

        // 批量推入
        redisTemplate.opsForList().rightPushAll(queueKey, listOf("msg3", "msg4", "msg5"))

        // 左侧弹出（从头部取）
        val message = redisTemplate.opsForList().leftPop(queueKey)

        // 阻塞弹出
        val blockedMessage = redisTemplate.opsForList()
            .leftPop(queueKey, 10, TimeUnit.SECONDS)

        // 获取范围
        val messages = redisTemplate.opsForList().range(queueKey, 0, -1)
    }

    /**
     * Set 操作
     */
    fun setOperations() {
        val tagsKey = "user:1:tags"

        // 添加成员
        redisTemplate.opsForSet().add(tagsKey, "java", "kotlin", "spring")

        // 获取所有成员
        val tags = redisTemplate.opsForSet().members(tagsKey)

        // 判断是否存在
        val hasJava = redisTemplate.opsForSet().isMember(tagsKey, "java")

        // 移除成员
        redisTemplate.opsForSet().remove(tagsKey, "kotlin")

        // 集合运算
        val anotherTagsKey = "user:2:tags"
        redisTemplate.opsForSet().add(anotherTagsKey, "kotlin", "python", "go")

        // 交集
        val intersection = redisTemplate.opsForSet().intersect(tagsKey, anotherTagsKey)

        // 并集
        val union = redisTemplate.opsForSet().union(tagsKey, anotherTagsKey)
    }

    /**
     * ZSet (有序集合) 操作
     */
    fun zsetOperations() {
        val leaderboardKey = "game:leaderboard"

        // 添加成员（带分数）
        redisTemplate.opsForZSet().add(leaderboardKey, "player1", 100.0)
        redisTemplate.opsForZSet().add(leaderboardKey, "player2", 85.0)
        redisTemplate.opsForZSet().add(leaderboardKey, "player3", 120.0)

        // 增加分数
        redisTemplate.opsForZSet().incrementScore(leaderboardKey, "player1", 10.0)

        // 获取排名（从 0 开始，分数从小到大）
        val rank = redisTemplate.opsForZSet().rank(leaderboardKey, "player1")

        // 获取排名（分数从大到小）
        val reverseRank = redisTemplate.opsForZSet().reverseRank(leaderboardKey, "player1")

        // 获取前 N 名
        val topPlayers = redisTemplate.opsForZSet()
            .reverseRangeWithScores(leaderboardKey, 0, 9)

        // 按分数范围查询
        val playersInRange = redisTemplate.opsForZSet()
            .rangeByScore(leaderboardKey, 90.0, 150.0)
    }
}

// ============================================
// 示例 2: 使用 RedisTemplateUtils 工具类
// ============================================

@Service
class RedisUtilsService(
    private val redisTemplateUtils: RedisTemplateUtils,
    private val stringRedisTemplateUtils: StringRedisTemplateUtils
) {

    /**
     * 使用工具类简化操作
     */
    fun utilsExamples() {
        // 设置缓存，30 分钟过期
        redisTemplateUtils.set("cache:user:1", mapOf("name" to "张三"), 1800)

        // 获取缓存
        val user = redisTemplateUtils.get("cache:user:1")

        // 删除缓存
        redisTemplateUtils.delete("cache:user:1")

        // 批量删除
        redisTemplateUtils.deleteKeys("cache:user:*")

        // 判断 Key 是否存在
        val exists = redisTemplateUtils.hasKey("cache:user:1")

        // 设置过期时间
        redisTemplateUtils.expire("cache:user:1", 3600)

        // 获取剩余过期时间
        val ttl = redisTemplateUtils.getExpire("cache:user:1")
    }

    /**
     * 字符串工具类使用
     */
    fun stringUtilsExamples() {
        // 设置字符串
        stringRedisTemplateUtils.set("config:app:version", "1.0.0", 86400)

        // 获取字符串
        val version = stringRedisTemplateUtils.get("config:app:version")

        // 递增计数器
        stringRedisTemplateUtils.increment("counter:page:view")
        stringRedisTemplateUtils.increment("counter:user:score", 10)
    }
}

// ============================================
// 示例 3: 使用 RedisScanUtils 扫描大量 Key
// ============================================

@Service
class RedisScanService(
    private val redisScanUtils: RedisScanUtils
) {

    /**
     * 扫描匹配的 Key
     * 注意：生产环境慎用 KEYS 命令，推荐使用 SCAN
     */
    fun scanKeys() {
        // 扫描所有用户缓存 Key
        val userKeys = redisScanUtils.scan("cache:user:*")

        userKeys.forEach { key ->
            println("Found key: $key")
        }
    }
}

// ============================================
// 示例 4: Spring Cache 注解
// ============================================

data class User(
    val id: Long,
    val name: String,
    val age: Int
)

@Service
class UserCacheService(
    private val redisTemplate: RedisTemplate<String, Any>
) {

    /**
     * 使用 @Cacheable 自动缓存
     */
    @Cacheable(value = ["users"], key = "#id")
    fun getUserById(id: Long): User? {
        // 模拟从数据库查询
        println("从数据库查询用户: $id")
        return User(id, "用户$id", 25)
    }

    /**
     * 手动管理缓存
     */
    fun manualCache(userId: Long): User? {
        val cacheKey = "user:$userId"

        // 先从缓存取
        val cached = redisTemplate.opsForValue().get(cacheKey) as? User
        if (cached != null) {
            return cached
        }

        // 缓存未命中，从数据库查询
        val user = queryFromDatabase(userId)

        // 写入缓存
        if (user != null) {
            redisTemplate.opsForValue().set(cacheKey, user, Duration.ofMinutes(30))
        }

        return user
    }

    private fun queryFromDatabase(userId: Long): User? {
        // 模拟数据库查询
        return User(userId, "用户$userId", 25)
    }
}

// ============================================
// 示例 5: Redisson 分布式锁
// ============================================

@Service
class DistributedLockService(
    private val redissonClient: RedissonClient
) {

    /**
     * 基础分布式锁
     */
    fun basicLock(orderId: String) {
        val lockKey = "lock:order:$orderId"
        val lock = redissonClient.getLock(lockKey)

        // 加锁
        lock.lock()
        try {
            // 执行业务逻辑
            println("处理订单: $orderId")
            Thread.sleep(1000)
        } finally {
            // 释放锁
            lock.unlock()
        }
    }

    /**
     * 带超时的分布式锁
     */
    fun lockWithTimeout(orderId: String): Boolean {
        val lockKey = "lock:order:$orderId"
        val lock = redissonClient.getLock(lockKey)

        // 尝试加锁：等待 10 秒，锁 30 秒后自动释放
        val acquired = lock.tryLock(10, 30, TimeUnit.SECONDS)

        if (acquired) {
            try {
                // 执行业务逻辑
                println("成功获取锁，处理订单: $orderId")
                return true
            } finally {
                lock.unlock()
            }
        } else {
            println("无法获取锁，订单可能正在被处理: $orderId")
            return false
        }
    }

    /**
     * 公平锁
     */
    fun fairLock(resourceId: String) {
        val lockKey = "lock:resource:$resourceId"
        val lock = redissonClient.getFairLock(lockKey)

        lock.lock()
        try {
            // 公平锁保证按请求顺序获取锁
            println("获取资源: $resourceId")
        } finally {
            lock.unlock()
        }
    }

    /**
     * 读写锁
     */
    fun readWriteLock(dataId: String) {
        val rwLock = redissonClient.getReadWriteLock("lock:data:$dataId")

        // 读操作（可以多个线程同时读）
        val readLock = rwLock.readLock()
        readLock.lock()
        try {
            println("读取数据: $dataId")
        } finally {
            readLock.unlock()
        }

        // 写操作（独占锁）
        val writeLock = rwLock.writeLock()
        writeLock.lock()
        try {
            println("写入数据: $dataId")
        } finally {
            writeLock.unlock()
        }
    }
}

// ============================================
// 示例 6: Redisson 分布式对象
// ============================================

@Service
class DistributedObjectService(
    private val redissonClient: RedissonClient
) {

    /**
     * 分布式 Bucket（桶）
     */
    fun bucketExample() {
        val bucket = redissonClient.getBucket<String>("bucket:config")

        // 设置值
        bucket.set("some-value")

        // 获取值
        val value = bucket.get()

        // 设置值，带过期时间
        bucket.set("value", 10, TimeUnit.MINUTES)
    }

    /**
     * 分布式 Map
     */
    fun mapExample() {
        val map = redissonClient.getMap<String, User>("map:users")

        // 添加元素
        map["user1"] = User(1, "张三", 25)
        map["user2"] = User(2, "李四", 30)

        // 获取元素
        val user = map["user1"]

        // 遍历
        map.forEach { (key, value) ->
            println("$key: $value")
        }
    }

    /**
     * 分布式 List
     */
    fun listExample() {
        val list = redissonClient.getList<String>("list:tasks")

        // 添加元素
        list.add("task1")
        list.add("task2")

        // 获取元素
        val first = list[0]

        // 遍历
        list.forEach { task ->
            println("Task: $task")
        }
    }

    /**
     * 分布式 Set
     */
    fun setExample() {
        val set = redissonClient.getSet<String>("set:tags")

        // 添加元素
        set.add("java")
        set.add("kotlin")
        set.add("spring")

        // 判断是否包含
        val hasJava = set.contains("java")

        // 遍历
        set.forEach { tag ->
            println("Tag: $tag")
        }
    }

    /**
     * 分布式队列
     */
    fun queueExample() {
        val queue = redissonClient.getQueue<String>("queue:messages")

        // 入队
        queue.offer("message1")
        queue.offer("message2")

        // 出队
        val message = queue.poll()

        // 阻塞出队
        val blockedMessage = queue.poll(10, TimeUnit.SECONDS)
    }

    /**
     * 分布式信号量
     */
    fun semaphoreExample() {
        val semaphore = redissonClient.getSemaphore("semaphore:resources")

        // 设置许可数量
        semaphore.trySetPermits(10)

        // 获取许可
        semaphore.acquire()
        try {
            println("获取到资源许可")
            // 执行业务逻辑
        } finally {
            // 释放许可
            semaphore.release()
        }
    }

    /**
     * 分布式闭锁（CountDownLatch）
     */
    fun countDownLatchExample() {
        val latch = redissonClient.getCountDownLatch("latch:init")

        // 设置计数
        latch.trySetCount(3)

        // 等待计数归零
        Thread {
            latch.await()
            println("所有初始化完成")
        }.start()

        // 其他线程完成后递减计数
        repeat(3) { i ->
            Thread {
                println("完成初始化步骤 ${i + 1}")
                latch.countDown()
            }.start()
        }
    }
}

// ============================================
// 示例 7: 实际业务场景
// ============================================

/**
 * 场景 1: 用户会话管理
 */
@Service
class SessionService(
    private val redisTemplate: RedisTemplate<String, Any>
) {

    fun createSession(userId: String, token: String) {
        val sessionKey = "session:$token"
        val sessionData = mapOf(
            "userId" to userId,
            "loginTime" to System.currentTimeMillis(),
            "ip" to "127.0.0.1"
        )

        // 会话 2 小时过期
        redisTemplate.opsForValue().set(sessionKey, sessionData, Duration.ofHours(2))
    }

    fun validateSession(token: String): Boolean {
        val sessionKey = "session:$token"
        return redisTemplate.hasKey(sessionKey)
    }

    fun logout(token: String) {
        val sessionKey = "session:$token"
        redisTemplate.delete(sessionKey)
    }
}

/**
 * 场景 2: 限流器
 */
@Service
class RateLimiterService(
    private val redisTemplate: RedisTemplate<String, Any>
) {

    /**
     * 简单的计数器限流
     * 限制每个用户每分钟最多 100 次请求
     */
    fun checkRateLimit(userId: String): Boolean {
        val key = "rate_limit:$userId"
        val current = redisTemplate.opsForValue().increment(key) ?: 0

        if (current == 1L) {
            // 第一次请求，设置过期时间
            redisTemplate.expire(key, Duration.ofMinutes(1))
        }

        return current <= 100
    }
}

/**
 * 场景 3: 排行榜
 */
@Service
class LeaderboardService(
    private val redisTemplate: RedisTemplate<String, Any>
) {

    fun addScore(userId: String, score: Double) {
        redisTemplate.opsForZSet().add("leaderboard:global", userId, score)
    }

    fun getTopPlayers(limit: Int): Set<Any>? {
        return redisTemplate.opsForZSet()
            .reverseRange("leaderboard:global", 0, (limit - 1).toLong())
    }

    fun getUserRank(userId: String): Long? {
        return redisTemplate.opsForZSet()
            .reverseRank("leaderboard:global", userId)
    }
}

/**
 * 场景 4: 防止重复提交
 */
@Service
class DuplicateSubmitService(
    private val redissonClient: RedissonClient
) {

    fun submitOrder(orderId: String, processFunc: () -> Unit): Boolean {
        val lockKey = "submit:order:$orderId"
        val lock = redissonClient.getLock(lockKey)

        // 尝试获取锁，不等待
        val acquired = lock.tryLock(0, 30, TimeUnit.SECONDS)

        if (!acquired) {
            // 已经在处理中
            return false
        }

        try {
            // 执行业务逻辑
            processFunc()
            return true
        } finally {
            lock.unlock()
        }
    }
}
