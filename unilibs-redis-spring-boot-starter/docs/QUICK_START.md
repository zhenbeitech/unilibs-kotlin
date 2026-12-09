# Unilibs Redis Starter 快速开始

## 5 分钟快速上手 ⚡

### 1. 添加依赖 (10 秒)

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-redis-spring-boot-starter:3.0.1")
}
```

### 2. 配置 Redis (30 秒)

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: yourpassword  # 可选
```

### 3. 开始使用 (1 分钟)

#### 基础缓存

```kotlin
@Service
class UserService(
    private val redisTemplate: RedisTemplate<String, Any>
) {
    fun cacheUser(user: User) {
        redisTemplate.opsForValue().set("user:${user.id}", user, 1, TimeUnit.HOURS)
    }
    
    fun getUser(userId: String): User? {
        return redisTemplate.opsForValue().get("user:$userId") as? User
    }
}
```

#### 分布式锁

```kotlin
@Service
class OrderService(
    private val redissonClient: RedissonClient
) {
    fun processOrder(orderId: String) {
        val lock = redissonClient.getLock("order:$orderId")
        lock.lock()
        try {
            // 处理订单
        } finally {
            lock.unlock()
        }
    }
}
```

#### 使用工具类

```kotlin
@Service
class CacheService(
    private val redisTemplateUtils: RedisTemplateUtils
) {
    fun cache(key: String, value: Any, seconds: Long = 3600) {
        redisTemplateUtils.set(key, value, seconds)
    }
    
    fun get(key: String): Any? {
        return redisTemplateUtils.get(key)
    }
}
```

## 常用场景速查 🔍

### 场景 1: 用户会话

```kotlin
// 创建会话
redisTemplate.opsForValue().set("session:$token", sessionData, Duration.ofHours(2))

// 验证会话
val isValid = redisTemplate.hasKey("session:$token")

// 销毁会话
redisTemplate.delete("session:$token")
```

### 场景 2: 限流

```kotlin
val key = "rate:$userId"
val count = redisTemplate.opsForValue().increment(key) ?: 0

if (count == 1L) {
    redisTemplate.expire(key, Duration.ofMinutes(1))
}

return count <= 100  // 每分钟最多 100 次
```

### 场景 3: 排行榜

```kotlin
// 添加分数
redisTemplate.opsForZSet().add("leaderboard", userId, score)

// 获取前 10 名
val top10 = redisTemplate.opsForZSet()
    .reverseRangeWithScores("leaderboard", 0, 9)

// 获取排名
val rank = redisTemplate.opsForZSet()
    .reverseRank("leaderboard", userId)
```

### 场景 4: 分布式锁（带超时）

```kotlin
val lock = redissonClient.getLock("resource:$id")

if (lock.tryLock(10, 30, TimeUnit.SECONDS)) {
    try {
        // 业务逻辑
    } finally {
        lock.unlock()
    }
} else {
    // 获取锁失败
}
```

### 场景 5: 计数器

```kotlin
// 递增
redisTemplate.opsForValue().increment("counter:page:view")

// 递增指定数量
redisTemplate.opsForValue().increment("counter:score", 10)

// 获取当前值
val count = redisTemplate.opsForValue().get("counter:page:view") as? Long
```

## 可用的 Bean 📦

| Bean                       | 类型                          | 说明                   |
|----------------------------|-------------------------------|------------------------|
| `redisTemplate`            | RedisTemplate<String, Object> | Spring Boot 默认       |
| `stringRedisTemplate`      | StringRedisTemplate           | Spring Boot 默认       |
| `soRedisTemplate`          | RedisTemplate<String, Any>    | 自定义（Jackson JSON） |
| `redisTemplateUtils`       | RedisTemplateUtils            | 工具类                 |
| `stringRedisTemplateUtils` | StringRedisTemplateUtils      | 字符串工具类           |
| `redissonClient`           | RedissonClient                | Redisson 客户端        |
| `redissonUtils`            | RedissonUtils                 | Redisson 工具类        |

## 配置参考 ⚙️

### 基础配置

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: yourpassword
      database: 0
      timeout: 10s
```

### 连接池配置（Lettuce）

```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 0
          max-wait: 10s
```

### 切换到 Jedis

**build.gradle.kts:**

```kotlin
implementation("tech.zhenbei:unilibs-redis-spring-boot-starter:3.0.1") {
    exclude(group = "io.lettuce", module = "lettuce-core")
}
implementation("redis.clients:jedis:5.2.0")
```

**application.yml:**

```yaml
spring:
  data:
    redis:
      jedis:
        pool:
          max-active: 8
```

## 进阶功能 🚀

### 使用 Spring Cache 注解

```kotlin
@Cacheable(value = ["users"], key = "#id")
fun getUserById(id: Long): User? {
    // 自动缓存
}

@CacheEvict(value = ["users"], key = "#id")
fun deleteUser(id: Long) {
    // 自动清除缓存
}
```

### Redisson 分布式对象

```kotlin
// 分布式 Map
val map = redissonClient.getMap<String, User>("users")
map["user1"] = User(1, "张三")

// 分布式队列
val queue = redissonClient.getQueue<String>("tasks")
queue.offer("task1")

// 分布式信号量
val semaphore = redissonClient.getSemaphore("resources")
semaphore.acquire()
```

## 故障排查 🔧

### 问题：连接失败

**检查配置：**

```bash
# 测试 Redis 连接
redis-cli -h localhost -p 6379 ping
```

**检查密码：**

```yaml
spring:
  data:
    redis:
      password: ${REDIS_PASSWORD}  # 使用环境变量
```

### 问题：序列化错误

**使用正确的 RedisTemplate：**

```kotlin
// ✅ 使用 soRedisTemplate（JSON 序列化）
@Autowired
@Qualifier("soRedisTemplate")
private lateinit var redisTemplate: RedisTemplate<String, Any>

// ❌ 不推荐使用默认 redisTemplate（JDK 序列化）
```

### 问题：分布式锁未释放

**使用 try-finally：**

```kotlin
val lock = redissonClient.getLock(key)
lock.lock()
try {
    // 业务逻辑
} finally {
    lock.unlock()  // 确保释放
}
```

**或使用带超时的锁：**

```kotlin
lock.lock(30, TimeUnit.SECONDS)  // 30 秒后自动释放
```

## 更多资源 📚

- [完整文档](./README.md) - 详细使用指南
- [迁移指南](./MIGRATION.md) - 版本升级说明
- [架构设计](./ARCHITECTURE.md) - 设计原理
- [配置示例](./docs/examples/) - 各种场景配置
- [代码示例](./docs/examples/UsageExamples.kt) - 完整示例代码

## 最佳实践 💡

1. **使用连接池**：配置合理的连接池参数
2. **设置过期时间**：避免内存泄漏
3. **使用工具类**：简化常用操作
4. **异常处理**：捕获 Redis 异常，提供降级策略
5. **Key 命名规范**：使用冒号分隔，如 `user:1:profile`
6. **批量操作**：使用 Pipeline 提升性能
7. **监控告警**：配置 Redis 监控和告警

---

**开始使用吧！** 🎉 遇到问题查看完整文档或提 Issue。
