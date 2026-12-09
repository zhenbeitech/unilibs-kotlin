# Unilibs Redis Starter 迁移指南

## 重构说明

本次重构的核心目标是 **最大化复用 Spring Boot 官方的 `spring-boot-starter-data-redis`**，减少重复造轮子，同时保留 Redisson
提供的分布式特性。

## 架构变更

### 之前的架构

```
unilibs-redis-starter
├── 自定义 RedisConnectionFactory (Jedis)
├── 自定义 RedisProperties
├── 自定义 RedisTemplate 配置
└── Redisson 集成
```

### 现在的架构

```
unilibs-redis-starter
├── 依赖 spring-boot-starter-data-redis (官方)
│   ├── RedisAutoConfiguration (自动配置)
│   ├── RedisProperties (标准配置)
│   └── RedisConnectionFactory (Lettuce 默认)
├── 扩展 RedisTemplate (自定义序列化)
└── Redisson 集成 (分布式特性)
    ├── 分布式锁
    ├── 分布式对象
    └── 分布式集合
```

## 主要变更

### 1. 依赖变更

#### 之前

```kotlin
// 自己管理 Redis 依赖
api(libs.spring.data.redis) {
    exclude(group = "io.lettuce", module = "lettuce-core")
}
api(libs.jedis)
```

#### 现在

```kotlin
// 直接依赖官方 Starter
api(libs.spring.boot.starter.data.redis)
api(libs.spring.boot.starter.cache)

// Redisson 扩展
api(libs.redisson.spring.data)
```

### 2. 配置属性变更

#### 之前（自定义配置）

```yaml
# 使用自定义的 UniRedisProperties
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: xxx
      database: 0
      timeout: PT10S
      jedis:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 0
          max-wait: PT10S
```

#### 现在（Spring Boot 标准配置）

```yaml
# 使用 Spring Boot 官方 RedisProperties
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: xxx
      database: 0
      timeout: 10s
      # Lettuce 连接池配置（默认客户端）
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 0
          max-wait: 10s
      # 或使用 Jedis（需要手动引入依赖）
      # jedis:
      #   pool:
      #     max-active: 8
```

### 3. 客户端选择

#### Lettuce（推荐，默认）

- Spring Boot 默认使用 Lettuce
- 基于 Netty，性能更好
- 支持异步、响应式编程
- 线程安全

```kotlin
// build.gradle.kts - 无需额外配置
dependencies {
    api(libs.spring.boot.starter.data.redis)
}
```

#### Jedis（可选）

如果需要使用 Jedis，添加依赖并排除 Lettuce：

```kotlin
dependencies {
    api(libs.spring.boot.starter.data.redis) {
        exclude(group = "io.lettuce", module = "lettuce-core")
    }
    api(libs.jedis)
}
```

### 4. Bean 变更

#### RedisTemplate Bean

- **之前**：完全自定义 `RedisConnectionFactory`
- **现在**：复用 Spring Boot 提供的 `RedisConnectionFactory`

#### Redisson 配置

- **之前**：使用自定义 `UniRedisProperties`
- **现在**：使用 Spring Boot 官方 `RedisProperties`
- **新增**：支持集群、哨兵模式

### 5. 新增功能

#### 集群模式支持

```yaml
spring:
  data:
    redis:
      cluster:
        nodes:
          - 192.168.1.1:6379
          - 192.168.1.2:6379
          - 192.168.1.3:6379
      password: xxx
```

#### 哨兵模式支持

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
      password: xxx
      database: 0
```

## 迁移步骤

### 步骤 1：更新配置文件

将 `application.yml` 中的 Jedis 配置改为 Lettuce（或保持 Jedis）：

```yaml
# 之前
spring:
  data:
    redis:
      jedis:
        pool:
          max-active: 8

# 之后（使用 Lettuce）
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 8
```

### 步骤 2：验证时间格式

Spring Boot 标准配置使用简化的时间格式：

```yaml
# 之前
timeout: PT10S

# 之后
timeout: 10s
```

### 步骤 3：测试连接

启动应用，验证 Redis 连接是否正常：

```kotlin
@Autowired
private lateinit var redisTemplate: RedisTemplate<String, Any>

@Autowired
private lateinit var redissonClient: RedissonClient

fun test() {
    // 测试 RedisTemplate
    redisTemplate.opsForValue().set("test:key", "value")
    
    // 测试 Redisson
    val lock = redissonClient.getLock("test:lock")
    lock.lock()
    try {
        // 业务逻辑
    } finally {
        lock.unlock()
    }
}
```

## 优势

### 1. 减少维护成本

- 不再需要维护自定义的连接工厂配置
- 直接使用 Spring Boot 官方配置
- 升级 Spring Boot 时更平滑

### 2. 更好的兼容性

- 支持 Spring Boot 所有官方特性
- 与其他 Spring 生态组件无缝集成
- 支持 Spring Boot 的配置属性绑定

### 3. 功能更丰富

- 自动支持集群、哨兵模式
- 可选 Lettuce 或 Jedis 客户端
- 更好的连接池管理

### 4. 保留扩展

- 自定义 RedisTemplate（序列化配置）
- Redisson 分布式特性完整保留
- 工具类（RedisTemplateUtils 等）保持不变

## 兼容性说明

### API 兼容

所有现有的工具类和方法保持不变：

- `RedisTemplateUtils`
- `StringRedisTemplateUtils`
- `RedisScanUtils`
- `RedissonUtils`

### 配置兼容

配置属性路径保持 `spring.data.redis.*`，只是具体字段略有调整（主要是 jedis → lettuce）。

## 常见问题

### Q: 必须迁移到 Lettuce 吗？

A: 不是，可以继续使用 Jedis，只需排除 Lettuce 依赖并添加 Jedis 依赖即可。

### Q: Redisson 还能用吗？

A: 完全可以，Redisson 的所有功能都保留了，且配置更简单。

### Q: 自定义的 RedisTemplate 还在吗？

A: 是的，`soRedisTemplate` 和 `ooRedisTemplate` 都保留了。

### Q: 如何选择 Lettuce 还是 Jedis？

A:

- **Lettuce**：推荐用于高并发、异步场景
- **Jedis**：适合传统同步、简单场景

## 总结

本次重构遵循"**不重复造轮子**"的原则，充分利用 Spring Boot 官方提供的成熟方案，同时保留了 Redisson
带来的分布式特性。这样既降低了维护成本，又提升了系统的可靠性和可扩展性。
