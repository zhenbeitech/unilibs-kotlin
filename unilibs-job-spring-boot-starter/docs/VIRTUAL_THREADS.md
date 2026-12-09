# Unilibs Job Starter 虚拟线程支持文档

## 概述

本 starter（`unilibs-job-spring-boot-starter`，版本随家族版本，见仓库根 `gradle/libs.versions.toml`）
内含 `@EnableAsync`，`@Async` 方法真实生效。执行器形态由 Spring Boot 标准开关
`spring.threads.virtual.enabled` 决定，starter 不引入额外配置键。

## 实际代码形态（以代码为准）

| 组件                                  | 行为                                                                                                                                                                                           | 生效条件                                        |
|---------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------|
| `VirtualThreadAsyncAutoConfiguration` | `@EnableAsync` + 虚拟线程执行器（`Executors.newVirtualThreadPerTaskExecutor()` 包装为 `TaskExecutorAdapter`），注册为 `applicationTaskExecutor` / `taskExecutor` / `virtualThreadTaskExecutor` | `spring.threads.virtual.enabled=true`           |
| `AsyncAutoConfiguration`              | `@EnableAsync` + `BeanPostProcessor`：为容器中已有的 `ThreadPoolTaskExecutor` bean 设置 TransmittableThreadLocal 装饰器                                                                        | `spring.threads.virtual.enabled=false` 或未配置 |

说明（与代码一一对应，此前版本文档中以下说法不实，已删）：

- **不存在** `spring.async-thread-pool.*` 配置段：starter 不自建线程池、不暴露线程池参数，
  传统模式只是给既有 `ThreadPoolTaskExecutor`（下游自定义或 Boot 自动配置的）打 TTL 装饰器，
  池参数仍由 Spring Boot / 下游自己管理；
- **不存在** SecurityContext 自动传递：`DelegatingSecurityContextAsyncTaskExecutor` 等安全侧包装
  属于（已拆出的）iam/security 模块的职责，本模块不涉及；
- TTL 装饰器不顶掉消费者已设置的 `TaskDecorator`：检测到既有装饰器时组合使用
  （先 TTL 包装再交原装饰器，外层再补一层 TTL 兜底）。

## 使用方法

### 启用虚拟线程（JDK 21+）

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

启用后启动日志出现（`VirtualThreadAsyncAutoConfiguration` 输出）：

```
========================================
启用虚拟线程模式 (Virtual Threads Mode)
JDK Version: <java.version>
Executor: VirtualThreadPerTaskExecutor
========================================
```

### 传统线程池模式（默认）

不配置或置 false 即走传统模式：`@Async` 使用容器中的 `ThreadPoolTaskExecutor`
（无则用 Spring 默认执行器），TTL 装饰器自动挂上。

### 使用 @Async

```kotlin
@Service
class AsyncService {

    @Async
    fun processAsync(data: String) {
        // 虚拟线程模式下在虚拟线程执行；传统模式在线程池线程执行
    }
}
```

### 手动使用执行器

```kotlin
@Service
class TaskService {

    @Autowired
    private lateinit var taskExecutor: AsyncTaskExecutor

    fun runTask() {
        taskExecutor.execute {
            // 执行器形态随 spring.threads.virtual.enabled 切换
        }
    }
}
```

## 注意事项

1. **CPU 密集型任务**：虚拟线程适合 I/O 密集型任务；CPU 密集型建议下游自建专用线程池并
   `@Async("cpuTaskExecutor")` 指定。
2. **synchronized 钉住**：虚拟线程在 `synchronized` 块中会被钉住（pinned），高竞争路径建议
   改用 `ReentrantLock`。
3. **数据库连接池**：虚拟线程不放大下游资源上限，连接池等仍需按下游实际容量配置。
4. **版本兼容**：虚拟线程要求 JDK 21+；传统模式无此要求。

## 排查

- 虚拟线程未生效：确认 JDK >= 21、`spring.threads.virtual.enabled: true`、启动日志含
  「启用虚拟线程模式」；
- TTL 不生效：确认处于传统模式（虚拟线程模式下 TTL 装饰器不参与），且执行器是
  `ThreadPoolTaskExecutor` 类型 bean。

## 参考

- [JEP 444: Virtual Threads](https://openjdk.org/jeps/444)
- [Spring Boot 虚拟线程支持](https://docs.spring.io/spring-boot/reference/features/executor.html#features.virtual-threads)
- 本模块 README：[../README.md](../README.md)
