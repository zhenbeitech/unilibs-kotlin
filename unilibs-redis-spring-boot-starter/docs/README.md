# Unilibs Redis Spring Boot Starter

基于 Spring Boot 官方 `spring-boot-starter-data-redis` 的扩展，提供 Redis 操作工具类和 Redisson 分布式特性。

## 特性

- ✅ **复用 Spring Boot 官方配置**：直接依赖 `spring-boot-starter-data-redis`，减少重复代码
- ✅ **灵活的客户端选择**：支持 Lettuce（默认）或 Jedis
- ✅ **自定义序列化**：提供 Jackson JSON 序列化的 RedisTemplate
- ✅ **Redisson 集成**：支持分布式锁、分布式对象等高级特性
- ✅ **多种部署模式**：支持单机、集群、哨兵模式
- ✅ **工具类封装**：提供便捷的 Redis 操作工具类

## 快速开始

### 1. 添加依赖

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-redis-spring-boot-starter:3.0.1")
}
```

### 2. 配置 Redis

#### 单机模式（默认使用 Lettuce）

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: yourpassword
      database: 0
      timeout: 10s
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 0
          max-wait: 10s
```

#### 集群模式

```yaml
spring:
  data:
    redis:
      cluster:
        nodes:
          - 192.168.1.1:6379
          - 192.168.1.2:6379
          - 192.168.1.3:6379
        max-redirects: 3
      password: yourpassword
      lettuce:
        pool:
          max-active: 8
```

#### 哨兵模式

```yaml
spring:
  data:
    redis:
      sentinel:
        master: mymaster
        nodes:
          - 192.168.1.1:26379
          - 192.168.1.2:26379
          - 192.168.1.3:26379
      password: yourpassword
      database: 0
```

### 3. 使用示例

> **注意：** 当前版本 Redisson 默认支持单机模式。如需集群/哨兵模式，请参考文档自定义配置。

#### 基础用法（RedisTemplate）

```kotlin
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.stereotype.Service

@Service
class UserService(
    private val redisTemplate: RedisTemplate<String, Any>
) {
    fun saveUser(userId: String, user: User) {
        redisTemplate.opsForValue().set("user:$userId", user, 1, TimeUnit.HOURS)
    }
    
    fun getUser(userId: String): User? {
        return redisTemplate.opsForValue().get("user:$userId") as? User
    }
}
```

#### 使用工具类

```kotlin
import tech.zhenbei.unilibs.redis.util.RedisTemplateUtils
import org.springframework.stereotype.Service

@Service
class CacheService(
    private val redisTemplateUtils: RedisTemplateUtils
) {
    fun cacheData(key: String, value: Any, expireSeconds: Long) {
        redisTemplateUtils.set(key, value, expireSeconds)
    }
    
    fun getData(key: String): Any? {
        return redisTemplateUtils.get(key)
    }
    
    fun deleteData(key: String) {
        redisTemplateUtils.delete(key)
    }
}
```

#### 使用 Redisson 分布式锁

```kotlin
import org.redisson.api.RedissonClient
import org.springframework.stereotype.Service
import java.util.concurrent.TimeUnit

@Service
class OrderService(
    private val redissonClient: RedissonClient
) {
    fun processOrder(orderId: String) {
        val lock = redissonClient.getLock("order:lock:$orderId")
        
        // 尝试加锁，最多等待 10 秒，锁 30 秒后自动释放
        if (lock.tryLock(10, 30, TimeUnit.SECONDS)) {
            try {
                // 业务逻辑
                println("Processing order: $orderId")
            } finally {
                lock.unlock()
            }
        } else {
            throw RuntimeException("无法获取订单锁")
        }
    }
}
```

#### 使用 Redisson 工具类

```kotlin
import tech.zhenbei.unilibs.redis.util.RedissonUtils
import org.springframework.stereotype.Service

@Service
class DistributedService(
    private val redissonUtils: RedissonUtils
) {
    fun executeWithLock(lockKey: String, action: () -> Unit) {
        redissonUtils.lock(lockKey) {
            action()
        }
    }
}
```

## 客户端选择

### Lettuce（推荐，默认）

**优势：**

- 基于 Netty，性能优秀
- 天然支持异步、响应式编程
- 线程安全，单个连接可多线程共享
- Spring Boot 默认客户端

**使用场景：**

- 高并发应用
- 异步/响应式应用
- 需要连接池的场景

### Jedis（可选）

**优势：**

- API 简单直接
- 社区成熟
- 适合同步场景

**使用场景：**

- 传统同步应用
- 简单的 Redis 操作

**切换到 Jedis：**

```kotlin
// build.gradle.kts
dependencies {
    implementation("tech.zhenbei:unilibs-redis-spring-boot-starter:3.0.1") {
        exclude(group = "io.lettuce", module = "lettuce-core")
    }
    implementation("redis.clients:jedis:5.2.0")
}
```

```yaml
# application.yml
spring:
  data:
    redis:
      jedis:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 0
          max-wait: 10s
```

## 可用的 Bean

### RedisTemplate

| Bean Name             | 类型                            | 说明                         |
|-----------------------|---------------------------------|------------------------------|
| `redisTemplate`       | `RedisTemplate<String, Object>` | Spring Boot 默认提供         |
| `stringRedisTemplate` | `StringRedisTemplate`           | Spring Boot 默认提供         |
| `soRedisTemplate`     | `RedisTemplate<String, Any>`    | 自定义序列化（Jackson JSON） |
| `ooRedisTemplate`     | `RedisTemplate<Any, Any>`       | 通用类型支持                 |

### 工具类

| Bean Name                  | 类型                       | 说明                       |
|----------------------------|----------------------------|----------------------------|
| `redisTemplateUtils`       | `RedisTemplateUtils`       | RedisTemplate 工具类       |
| `stringRedisTemplateUtils` | `StringRedisTemplateUtils` | StringRedisTemplate 工具类 |
| `redisScanUtils`           | `RedisScanUtils`           | Redis 扫描工具类           |

### Redisson

| Bean Name        | 类型             | 说明            |
|------------------|------------------|-----------------|
| `redissonClient` | `RedissonClient` | Redisson 客户端 |
| `redissonUtils`  | `RedissonUtils`  | Redisson 工具类 |

## Redisson 功能

> **重要提示：** 当前版本的 Redisson 默认仅支持单机模式。集群和哨兵模式需要自定义配置，详见下方扩展配置部分。

### 分布式锁

```kotlin
val lock = redissonClient.getLock("myLock")
lock.lock()
try {
    // 业务逻辑
} finally {
    lock.unlock()
}
```

### 分布式对象

```kotlin
val bucket = redissonClient.getBucket<String>("myBucket")
bucket.set("value")
val value = bucket.get()
```

### 分布式集合

```kotlin
val map = redissonClient.getMap<String, Int>("myMap")
map["key"] = 123

val list = redissonClient.getList<String>("myList")
list.add("item")
```

### 分布式信号量

```kotlin
val semaphore = redissonClient.getSemaphore("mySemaphore")
semaphore.trySetPermits(10)
semaphore.acquire()
try {
    // 业务逻辑
} finally {
    semaphore.release()
}
```

## 配置属性

所有配置遵循 Spring Boot 标准 `spring.data.redis.*` 规范。

### 通用配置

| 属性                         | 说明       | 默认值    |
|------------------------------|------------|-----------|
| `spring.data.redis.host`     | Redis 主机 | localhost |
| `spring.data.redis.port`     | Redis 端口 | 6379      |
| `spring.data.redis.password` | Redis 密码 | -         |
| `spring.data.redis.database` | 数据库索引 | 0         |
| `spring.data.redis.timeout`  | 连接超时   | 10s       |

### Lettuce 配置

| 属性                                        | 说明         | 默认值 |
|---------------------------------------------|--------------|--------|
| `spring.data.redis.lettuce.pool.max-active` | 最大连接数   | 8      |
| `spring.data.redis.lettuce.pool.max-idle`   | 最大空闲连接 | 8      |
| `spring.data.redis.lettuce.pool.min-idle`   | 最小空闲连接 | 0      |
| `spring.data.redis.lettuce.pool.max-wait`   | 最大等待时间 | -1ms   |

### 集群配置

| 属性                                      | 说明           |
|-------------------------------------------|----------------|
| `spring.data.redis.cluster.nodes`         | 集群节点列表   |
| `spring.data.redis.cluster.max-redirects` | 最大重定向次数 |

### 哨兵配置

| 属性                                | 说明         |
|-------------------------------------|--------------|
| `spring.data.redis.sentinel.master` | 主节点名称   |
| `spring.data.redis.sentinel.nodes`  | 哨兵节点列表 |

## Redisson 扩展配置

### 单机模式（默认）

默认配置已支持单机模式，无需额外配置：

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: yourpassword
      database: 0
```

### 集群模式（自定义配置）

如需使用 Redisson 集群模式，请自定义 `RedissonClient` Bean：

```kotlin
import org.redisson.Redisson
import org.redisson.api.RedissonClient
import org.redisson.client.codec.StringCodec
import org.redisson.config.Config
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary

@Configuration
class RedissonClusterConfig {
    
    @Bean
    @Primary
    fun redissonClient(
        @Value("\${spring.data.redis.cluster.nodes}") nodes: List<String>,
        @Value("\${spring.data.redis.password:}") password: String?
    ): RedissonClient {
        val config = Config()
        val clusterConfig = config.useClusterServers()
        
        nodes.forEach { node ->
            clusterConfig.addNodeAddress("redis://$node")
        }
        
        if (!password.isNullOrBlank()) {
            clusterConfig.password = password
        }
        
        config.codec = StringCodec()
        return Redisson.create(config)
    }
}
```

配置文件：

```yaml
spring:
  data:
    redis:
      cluster:
        nodes:
          - 192.168.1.1:6379
          - 192.168.1.2:6379
          - 192.168.1.3:6379
      password: yourpassword
```

### 哨兵模式（自定义配置）

```kotlin
@Configuration
class RedissonSentinelConfig {
    
    @Bean
    @Primary
    fun redissonClient(
        @Value("\${spring.data.redis.sentinel.master}") master: String,
        @Value("\${spring.data.redis.sentinel.nodes}") nodes: List<String>,
        @Value("\${spring.data.redis.password:}") password: String?,
        @Value("\${spring.data.redis.database:0}") database: Int
    ): RedissonClient {
        val config = Config()
        val sentinelConfig = config.useSentinelServers()
        
        sentinelConfig.setMasterName(master)
        nodes.forEach { node ->
            sentinelConfig.addSentinelAddress("redis://$node")
        }
        
        if (!password.isNullOrBlank()) {
            sentinelConfig.password = password
        }
        
        sentinelConfig.database = database
        config.codec = StringCodec()
        
        return Redisson.create(config)
    }
}
```

配置文件：

```yaml
spring:
  data:
    redis:
      sentinel:
        master: mymaster
        nodes:
          - 192.168.1.1:26379
          - 192.168.1.2:26379
          - 192.168.1.3:26379
      password: yourpassword
      database: 0
```

## 迁移指南

如果你从旧版本升级，请参考 [MIGRATION.md](./MIGRATION.md)。

## 许可证

Apache License 2.0
