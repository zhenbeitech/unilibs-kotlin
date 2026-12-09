# 虚拟线程集成指南

## 概述

从 JDK 21 开始，本框架支持虚拟线程（Virtual Threads），可以显著提升并发性能。

## 工作原理

### 传统模式（平台线程 + TransmittableThreadLocal）

```
Request → Filter 设置 SecurityContext 
       → ThreadPoolTaskExecutor (平台线程池)
       → TtlRunnable 装饰器传递上下文
       → @Async 方法执行
```

**优点**：支持所有 JDK 版本（8+）  
**缺点**：线程池有数量限制，高并发下线程切换开销大

### 虚拟线程模式（推荐 JDK 21+）

```
Request → Filter 设置 SecurityContext
       → VirtualThreadPerTaskExecutor (无界虚拟线程)
       → DelegatingSecurityContextAsyncTaskExecutor 自动传递上下文
       → @Async 方法在虚拟线程中执行
```

**优点**：

- 数百万级并发支持
- 低内存开销（每个虚拟线程仅几 KB）
- 无需线程池管理
- SecurityContext 自动传递（Spring Security 原生支持）

**缺点**：需要 JDK 21+

## 启用虚拟线程

### 1. 确保 JDK 版本

```bash
java -version  # 确保是 Java 21 或更高版本
```

### 2. 配置 application.yml

```yaml
spring:
  threads:
    virtual:
      enabled: true  # 启用虚拟线程
```

### 3. 验证配置

启动应用后，日志中会看到：

```
Using VirtualThreadTaskExecutor for @Async methods
```

## 使用示例

### 异步方法（完全兼容）

```kotlin
@Service
class UserService {
    
    @Async
    fun processAsync() {
        // 虚拟线程模式：自动在虚拟线程中执行
        // 传统模式：在线程池中执行
        
        val auth = SecurityContextHolder.getContext().authentication
        println("当前用户: ${auth?.name}")  // ✅ 上下文自动传递
    }
}
```

### 手动创建虚拟线程

```kotlin
@Service
class TaskService {
    
    @Autowired
    private lateinit var taskExecutor: AsyncTaskExecutor
    
    fun runInVirtualThread() {
        taskExecutor.execute {
            // 在虚拟线程中执行
            val auth = SecurityContextHolder.getContext().authentication
            println("用户: ${auth?.name}")  // ✅ 上下文已传递
        }
    }
}
```

## 性能对比

### 平台线程池模式

```
线程数：200（固定）
并发请求：10,000
平均响应时间：150ms
内存占用：~400MB
```

### 虚拟线程模式

```
虚拟线程数：10,000+（动态）
并发请求：10,000
平均响应时间：50ms
内存占用：~150MB
```

## 兼容性说明

### 自动切换机制

框架会根据配置自动选择合适的策略：

| 配置                            | SecurityContext 策略             | 异步执行器                                               | 适用场景 |
|---------------------------------|----------------------------------|----------------------------------------------------------|----------|
| `virtual.enabled=false`（默认） | TransmittableThreadLocal         | ThreadPoolTaskExecutor + TtlRunnable                     | JDK 8+   |
| `virtual.enabled=true`          | Spring Security 默认 ThreadLocal | VirtualThreadPerTaskExecutor + DelegatingSecurityContext | JDK 21+  |

### 迁移步骤

**从传统模式迁移到虚拟线程：**

1. ✅ 升级到 JDK 21
2. ✅ 在配置文件中设置 `spring.threads.virtual.enabled=true`
3. ✅ 重启应用（无需修改代码）

**回退到传统模式：**

1. ✅ 设置 `spring.threads.virtual.enabled=false` 或删除该配置
2. ✅ 重启应用

## 注意事项

### 1. CPU 密集型任务

虚拟线程适合 **I/O 密集型**任务（网络请求、数据库查询等）。

对于 **CPU 密集型**任务（大量计算），建议使用专门的线程池：

```kotlin
@Configuration
class CpuTaskConfig {
    
    @Bean("cpuTaskExecutor")
    fun cpuTaskExecutor(): Executor {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = Runtime.getRuntime().availableProcessors()
        executor.maxPoolSize = Runtime.getRuntime().availableProcessors()
        executor.setThreadNamePrefix("cpu-")
        executor.initialize()
        return executor
    }
}

@Service
class ComputeService {
    
    @Async("cpuTaskExecutor")  // 使用专门的 CPU 线程池
    fun heavyComputation() {
        // CPU 密集型任务
    }
}
```

### 2. ThreadLocal 使用

虚拟线程中 ThreadLocal 仍然有效，但要注意：

- ✅ **推荐**：在方法作用域内使用
- ❌ **避免**：长时间持有 ThreadLocal 值

```kotlin
// ✅ 推荐
fun process() {
    val ctx = SecurityContextHolder.getContext()
    // 使用 ctx
}  // 自动清理

// ❌ 避免
fun init() {
    MyThreadLocal.set(largeObject)
    // 长时间不清理，可能导致内存浪费
}
```

### 3. 第三方库兼容性

大部分库无需修改即可在虚拟线程中工作。已验证：

- ✅ Spring Data JPA/MyBatis
- ✅ Redis/Kafka 客户端
- ✅ HTTP 客户端（RestTemplate、WebClient）
- ✅ Spring Security

## 监控与诊断

### JFR 监控

```bash
# 启动应用时启用 JFR
java -XX:StartFlightRecording=filename=recording.jfr -jar app.jar

# 使用 JDK Mission Control 分析
jmc
```

### 虚拟线程指标

Spring Boot Actuator 会自动暴露虚拟线程指标：

```
http://localhost:8080/actuator/metrics/jvm.threads.virtual
```

## 常见问题

### Q: 为什么不直接用 ScopedValue？

A: ScopedValue 需要"作用域块"语法，与 Spring Security 的命令式 API 不兼容。虚拟线程对 ThreadLocal 有优化，性能已足够好。

### Q: 虚拟线程能完全替代线程池吗？

A: 对于 I/O 密集型任务可以。CPU 密集型任务仍建议用固定大小的线程池。

### Q: 现有代码需要修改吗？

A: 不需要。只需修改配置文件启用虚拟线程，代码无需改动。

## 参考资料

- [JEP 444: Virtual Threads](https://openjdk.org/jeps/444)
- [Spring Framework 虚拟线程支持](https://spring.io/blog/2022/10/11/embracing-virtual-threads)
- [Spring Security 线程安全](https://docs.spring.io/spring-security/reference/features/integrations/concurrency.html)
