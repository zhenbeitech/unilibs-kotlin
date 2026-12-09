# Unilibs Redis Starter 架构设计

## 设计原则

### 1. 最大化复用原则

**不重复造轮子**，充分利用 Spring Boot 官方提供的成熟方案：

- 依赖 `spring-boot-starter-data-redis` 作为基础
- 使用 Spring Boot 官方的 `RedisProperties`
- 复用官方的 `RedisConnectionFactory`

### 2. 扩展而非替换

在 Spring Boot 官方配置的基础上 **扩展**功能，而不是替换：

- 保留官方的自动配置
- 使用 `@ConditionalOnMissingBean` 确保不冲突
- 提供额外的工具类和定制化 Bean

### 3. 职责分离

明确各层职责，各司其职：

- **Spring Boot 官方层**：提供基础连接、配置管理
- **Unilibs 扩展层**：提供自定义序列化、工具类
- **Redisson 层**：提供分布式特性（锁、对象等）

## 架构层次

```
┌─────────────────────────────────────────────────┐
│          Application Layer (应用层)              │
│  使用 RedisTemplate、RedissonClient、工具类      │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│       Unilibs Redis Starter (扩展层)             │
│  - RedisTemplateUtils (工具类)                   │
│  - StringRedisTemplateUtils (工具类)             │
│  - RedisScanUtils (扫描工具)                     │
│  - RedissonUtils (Redisson 工具)                │
│  - Custom RedisTemplate (自定义序列化)           │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│     Spring Boot Redis (官方基础层)               │
│  - RedisAutoConfiguration                        │
│  - RedisProperties (标准配置)                    │
│  - RedisConnectionFactory (Lettuce/Jedis)       │
│  - Default RedisTemplate & StringRedisTemplate  │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│           Redis Client (客户端层)                │
│  Lettuce (默认) 或 Jedis (可选)                  │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│      Redisson (分布式特性层，独立)                │
│  - 分布式锁                                       │
│  - 分布式对象                                     │
│  - 分布式集合                                     │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│            Redis Server (服务端)                 │
│  单机 / 集群 / 哨兵                               │
└─────────────────────────────────────────────────┘
```

## 核心组件

### 1. RedisTemplateAutoConfiguration

**职责：**

- 在 `RedisAutoConfiguration` 之后执行
- 注册工具类 Bean
- 启用缓存支持

**条件：**

```kotlin
@AutoConfiguration(after = [RedisAutoConfiguration::class])
@ConditionalOnClass(RedisOperations::class)
@ConditionalOnBean(RedisConnectionFactory::class)
```

**提供的 Bean：**

- `redisTemplateUtils`
- `stringRedisTemplateUtils`
- `redisScanUtils`

### 2. RedisTemplateConfiguration

**职责：**

- 提供自定义序列化的 RedisTemplate
- 使用 Jackson JSON 序列化替代 JDK 序列化

**提供的 Bean：**

- `soRedisTemplate` - RedisTemplate<String, Any>
- `ooRedisTemplate` - RedisTemplate<Any, Any>

**序列化策略：**

- Key: `StringRedisSerializer`
- Value: `Jackson2JsonRedisSerializer`
- HashKey: `StringRedisSerializer`
- HashValue: `Jackson2JsonRedisSerializer`

### 3. RedissonAutoConfiguration

**职责：**

- 在 `RedisAutoConfiguration` 之后执行
- 提供 Redisson 客户端和工具类

**条件：**

```kotlin
@AutoConfiguration(after = [RedisAutoConfiguration::class])
@ConditionalOnClass(RedissonClient::class)
@ConditionalOnBean(RedisConnectionFactory::class)
```

**提供的 Bean：**

- `redissonUtils`

### 4. RedissonConfiguration

**职责：**

- 创建 RedissonClient
- 支持单机、集群、哨兵模式
- 使用 Spring Boot 官方 `RedisProperties`

**配置策略：**

```kotlin
when {
    redisProperties.cluster != null -> 集群模式
    redisProperties.sentinel != null -> 哨兵模式
    else -> 单机模式（默认）
}
```

**可选功能：**

- 提供 `RedissonConnectionFactory`（仅在没有其他 ConnectionFactory 时）
- 允许使用 Redisson 作为 Spring Data Redis 的底层实现

## 配置流程

### 启动流程

```
1. Spring Boot 启动
   ↓
2. 加载 RedisAutoConfiguration (Spring Boot 官方)
   - 根据 RedisProperties 创建 RedisConnectionFactory
   - 创建默认的 RedisTemplate 和 StringRedisTemplate
   ↓
3. 加载 RedisTemplateAutoConfiguration (Unilibs)
   - 导入 RedisTemplateConfiguration
   - 创建自定义的 soRedisTemplate、ooRedisTemplate
   - 创建工具类 Bean (redisTemplateUtils 等)
   ↓
4. 加载 RedissonAutoConfiguration (Unilibs)
   - 导入 RedissonConfiguration
   - 创建 RedissonClient (基于 RedisProperties)
   - 创建 redissonUtils
   ↓
5. 应用可以使用所有 Bean
```

## 客户端选择机制

### Lettuce (默认)

**依赖：**

```kotlin
api(libs.spring.boot.starter.data.redis)
// 自动包含 lettuce-core
```

**连接工厂：**

```
Spring Boot 自动创建 LettuceConnectionFactory
```

**优势：**

- 异步、非阻塞
- 线程安全
- 性能优秀

### Jedis (可选)

**依赖：**

```kotlin
api(libs.spring.boot.starter.data.redis) {
    exclude(group = "io.lettuce", module = "lettuce-core")
}
api(libs.jedis)
```

**连接工厂：**

```
Spring Boot 自动创建 JedisConnectionFactory
```

**优势：**

- API 简单
- 传统同步模式

## Redisson 集成策略

### 当前实现（单机模式）

```
RedisConnectionFactory (Lettuce/Jedis)
    ↓
RedisTemplate (用于常规操作)

RedissonClient (独立连接，单机模式)
    ↓
分布式锁、对象、集合
```

**特点：**

- Redisson 独立创建连接
- 默认支持单机模式
- 与 RedisTemplate 并行使用
- 互不干扰

**配置：**

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: yourpassword
      database: 0
```

### 扩展支持集群/哨兵模式

如需支持集群或哨兵模式，可以自定义 `RedissonClient` Bean：

```kotlin
@Bean
@Primary
fun customRedissonClient(
    @Value("\${spring.data.redis.cluster.nodes}") nodes: List<String>
): RedissonClient {
    val config = Config()
    val clusterConfig = config.useClusterServers()
    nodes.forEach { node ->
        clusterConfig.addNodeAddress("redis://$node")
    }
    config.codec = StringCodec()
    return Redisson.create(config)
}
```

### 可选：统一连接模式

```kotlin
@Bean
@ConditionalOnMissingBean(RedisConnectionFactory::class)
fun redissonConnectionFactory(redissonClient: RedissonClient): RedissonConnectionFactory {
    return RedissonConnectionFactory(redissonClient)
}
```

**特点：**

- 使用 Redisson 作为底层客户端
- RedisTemplate 也通过 Redisson 操作
- 统一连接管理

## 序列化策略

### 默认序列化（Spring Boot 官方）

- **Key**: StringRedisSerializer
- **Value**: JdkSerializationRedisSerializer (不推荐，二进制)

### 自定义序列化（Unilibs）

- **Key**: StringRedisSerializer (字符串)
- **Value**: Jackson2JsonRedisSerializer (JSON)

**优势：**

- 可读性好（JSON 格式）
- 跨语言兼容
- 便于调试

### 示例对比

**JDK 序列化（默认）：**

```
\xac\xed\x00\x05sr\x00\x1dcom.example.User...
```

**JSON 序列化（Unilibs）：**

```json
{"id":1,"name":"张三","age":25}
```

## 扩展点

### 1. 自定义 RedisTemplate

```kotlin
@Bean
@Primary // 覆盖默认
fun customRedisTemplate(
    redisConnectionFactory: RedisConnectionFactory
): RedisTemplate<String, Any> {
    // 自定义配置
}
```

### 2. 自定义序列化器

```kotlin
@Bean
fun customSerializer(): RedisSerializer<Any> {
    // 实现自定义序列化
}
```

### 3. 自定义 Redisson 配置

```kotlin
@Bean
@Primary
fun customRedissonClient(redisProperties: RedisProperties): RedissonClient {
    val config = Config()
    // 高级配置
    return Redisson.create(config)
}
```

## 性能优化

### 1. 连接池配置

```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 16  # 根据并发调整
          max-idle: 8
          min-idle: 2
          max-wait: 10s
```

### 2. 超时配置

```yaml
spring:
  data:
    redis:
      timeout: 3s  # 合理设置超时
      lettuce:
        shutdown-timeout: 100ms
```

### 3. Redisson 配置

```kotlin
singleServerConfig.apply {
    connectionPoolSize = 64
    connectionMinimumIdleSize = 10
    idleConnectionTimeout = 10000
    timeout = 3000
}
```

## 最佳实践

### 1. 使用场景选择

| 场景       | 推荐方案                 |
|------------|--------------------------|
| 简单缓存   | RedisTemplate            |
| 分布式锁   | RedissonClient           |
| 分布式对象 | RedissonClient           |
| 高并发读写 | Lettuce + RedisTemplate  |
| 批量操作   | Pipeline (RedisTemplate) |

### 2. 异常处理

```kotlin
try {
    redisTemplate.opsForValue().set(key, value)
} catch (e: RedisConnectionFailureException) {
    // 处理连接失败
    log.error("Redis connection failed", e)
    // 降级策略
}
```

### 3. 分布式锁使用

```kotlin
val lock = redissonClient.getLock(key)
try {
    if (lock.tryLock(waitTime, leaseTime, TimeUnit.SECONDS)) {
        try {
            // 业务逻辑
        } finally {
            lock.unlock()
        }
    } else {
        // 获取锁失败
    }
} catch (e: InterruptedException) {
    Thread.currentThread().interrupt()
}
```

## 总结

Unilibs Redis Starter 通过 **复用 + 扩展**的架构设计，在充分利用 Spring Boot 官方成熟方案的基础上，提供了：

1. 便捷的工具类封装
2. 优化的序列化配置
3. Redisson 分布式特性
4. 灵活的客户端选择
5. 完整的部署模式支持

这样的设计既降低了维护成本，又保证了功能的完整性和扩展性。
