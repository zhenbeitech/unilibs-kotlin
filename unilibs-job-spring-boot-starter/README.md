# UniLibs Job Spring Boot Starter

基于 Quartz 和 Spring Async 的任务处理模块，提供定时任务和异步任务的完整解决方案。

## 功能特性

### 1. 定时任务支持

- 基于 Quartz 框架
- 支持 CRON 表达式（6 段 Spring 风格 / 7 段 Quartz 风格）与固定间隔触发
- 配置驱动的幂等注册：yaml 声明注册清单，启动时先删后建、停用条目撤任务
- 任务重试机制
- 任务日志记录（默认 slf4j 兜底，可替换 DB 实现）
- 动态任务管理（添加、更新、删除、暂停、恢复）

### 2. 异步任务支持

- 基于 Spring Async
- TransmittableThreadLocal 支持，解决父子线程传值问题
- 线程池任务装饰器

## 快速开始

### 1. 添加依赖

版本随家族版本统一管理（见仓库根 `gradle/libs.versions.toml` 的 `unilibs` 键，当前 5.0.1）：

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-job-spring-boot-starter:5.0.1")
}
```

### 2. 配置 Quartz（可选）

```yaml
spring:
  quartz:
    job-store-type: memory  # 使用内存存储，生产环境建议使用 jdbc
    scheduler-name: UniLibsScheduler
    startup-delay: 30s
    auto-startup: true
    overwrite-existing-jobs: true
```

### 3. 创建任务处理器

```kotlin
@Component("sampleJobHandler")
class SampleJobHandler : JobHandler {

    override fun execute(param: String?): String? {
        println("执行定时任务，参数：$param")
        // 你的业务逻辑
        return "任务执行成功"
    }
}
```

### 4. 配置驱动的任务注册（推荐）

固定调度器无需手写注册代码：在 yaml 里声明注册清单，应用启动时由 `JobRegistrationRunner` 幂等注册
（存在即先删后建，重启/改配置都收敛到配置声明的状态）：

```yaml
unilibs:
  job:
    registrations:
      # 触发方式一：cron（6 段 Spring 风格自动归一化，7 段 Quartz 风格原样可用）
      - handler-name: sampleJobHandler
        param: "测试参数"
        cron: "0 */5 * * * ?"        # 每 5 分钟执行一次
        retry-count: 3
        retry-interval: 1000

      # 触发方式二：固定间隔（SimpleTrigger repeatForever，可配首发延迟）
      - handler-name: pollJobHandler
        interval-ms: 5000            # 每 5 秒触发一次
        initial-delay-ms: 8000       # 首次触发延迟 8 秒（默认 0）

      # 停用条目：确保该任务不在调度器中（存在则删除），配置即真相
      - handler-name: retiredJobHandler
        cron: "0 0 3 * * ?"
        enabled: false
```

注册语义：

- **恰有其一**：每条 `cron` 与 `interval-ms` 必须二选一，都填或都不填启动即失败（fail-fast，异常带条目名）；
- **幂等**：任务已存在则先删再建（不走 updateJob），改 cron/interval 后重启即生效；
- **handler 缺失容忍**：`handler-name` 对应 bean 不存在或类型不是 `JobHandler` 时 WARN 跳过、
  不阻断启动（下游用 `@ConditionalOnProperty` 裁剪调度器是合法形态）；
- **enabled=false 撤任务**：条目停用后重启即从调度器移除；
- 注册完成输出摘要日志（成功 N / 撤销 M / 跳过 K 及原因）。

### 5. 使用 SchedulerManager 管理任务（动态）

运行期动态增删仍走 `SchedulerManager`：

```kotlin
@Autowired
private lateinit var schedulerManager: SchedulerManager

// 添加定时任务（cron 风格）
schedulerManager.addJob(
    jobId = 1L,
    jobHandlerName = "sampleJobHandler",
    jobHandlerParam = "测试参数",
    cronExpression = "0 */5 * * * ?", // 每5分钟执行一次（6 段 Spring 风格亦可，内部归一化）
    retryCount = 3,
    retryInterval = 1000
)

// 添加固定间隔任务
schedulerManager.addIntervalJob(
    jobId = 2L,
    jobHandlerName = "pollJobHandler",
    jobHandlerParam = null,
    intervalMs = 5_000L,             // 每 5 秒触发一次
    initialDelayMs = 0L,             // 首发延迟
    retryCount = 0,
    retryInterval = 1000
)

// 立即触发任务
schedulerManager.triggerJob(1L, "sampleJobHandler", "立即执行参数")

// 暂停任务
schedulerManager.pauseJob("sampleJobHandler")

// 恢复任务
schedulerManager.resumeJob("sampleJobHandler")

// 删除任务
schedulerManager.deleteJob("sampleJobHandler")
```

### 6. 异步任务

```kotlin
@Service
class AsyncService {

    @Async
    fun processAsync(data: String) {
        // 异步处理逻辑
        println("异步处理数据：$data")
    }
}
```

## 核心组件

### JobHandler

任务处理器接口，所有定时任务都需要实现此接口：

```kotlin
interface JobHandler {
    @Throws(Exception::class)
    fun execute(param: String?): String?
}
```

### SchedulerManager

Quartz 调度器管理器，提供任务的完整生命周期管理：

- `addJob()` - 添加定时任务（cron 触发；6 段 Spring 风格 cron 内部经 `normalizeCron` 归一化后交 Quartz）
- `addIntervalJob()` - 添加固定间隔任务（SimpleTrigger repeatForever + 可选首发延迟）
- `updateJob()` - 更新任务配置
- `deleteJob()` - 删除任务
- `pauseJob()` - 暂停任务
- `resumeJob()` - 恢复任务
- `triggerJob()` - 立即触发任务

### JobLogFrameworkService

任务日志服务接口，用于记录任务执行日志：

```kotlin
interface JobLogFrameworkService {
    fun createJobLog(jobId: Long, beginTime: LocalDateTime, 
                    jobHandlerName: String, jobHandlerParam: String?, 
                    executeIndex: Int): Long
    
    fun updateJobLogResultAsync(logId: Long, endTime: LocalDateTime, 
                               duration: Int, success: Boolean, result: String?)
}
```

下游未提供自定义实现时，starter 兜底注册 `Slf4jJobLogFrameworkService`（任务开始/结束落 slf4j 日志）；
下游提供 DB 实现时自动让位（`@ConditionalOnMissingBean`）。

## 配置说明

### 自动配置类

1. **QuartzAutoConfiguration** - Quartz 定时任务自动配置（装配 `SchedulerManager`、配置注册 Runner、日志兜底）
2. **AsyncAutoConfiguration** - 异步任务自动配置（传统线程池模式：`@EnableAsync` + TTL 装饰器）
3. **VirtualThreadAsyncAutoConfiguration** - 虚拟线程异步任务自动配置（`spring.threads.virtual.enabled=true` 时生效）

### 枚举类

**JobDataKeyEnum** - 定义 Quartz Job 数据的 key：

- `JOB_ID` - 任务编号
- `JOB_HANDLER_NAME` - 任务处理器名称
- `JOB_HANDLER_PARAM` - 任务参数
- `JOB_RETRY_COUNT` - 重试次数
- `JOB_RETRY_INTERVAL` - 重试间隔

## 高级特性

### 1. 任务重试机制

当任务执行失败时，支持自动重试：

```kotlin
schedulerManager.addJob(
    jobId = 1L,
    jobHandlerName = "retryableJobHandler",
    jobHandlerParam = "参数",
    cronExpression = "0 0 */1 * * ?",
    retryCount = 5,        // 最多重试5次
    retryInterval = 2000   // 每次重试间隔2秒
)
```

### 2. TransmittableThreadLocal 支持

自动为 ThreadPoolTaskExecutor 添加 TTL 装饰器，解决父子线程间的变量传递问题。

### 3. 任务并发控制

使用 `@DisallowConcurrentExecution` 注解确保同一任务不会并发执行。

## 注意事项

1. **JobHandler Bean 名称**：`jobHandlerName` 必须与 Spring Bean 的名称一致
2. **任务参数**：所有任务参数都通过字符串传递，需要在 JobHandler 中自行解析
3. **异常处理**：JobHandler 中的异常会被捕获并记录到日志中
4. **线程安全**：JobHandler 实现类需要考虑线程安全性
5. **CRON 表达式**：支持 7 段 Quartz 风格与 6 段 Spring 风格（`秒 分 时 日 月 周`，dom/dow 双 `*` 时自动把 dow 置 `?`）
6. **异步任务**：`@Async` 由 starter 内 `@EnableAsync` 真实启用；虚拟线程/传统线程池两形态见 `docs/VIRTUAL_THREADS.md`

## 示例项目

完整的使用示例请参考测试用例：`JobModuleTest.kt`、`JobRegistrationRunnerTest.kt`（配置注册）、
`SchedulerManagerCronIntervalTest.kt`（cron 归一化与固定间隔）

## 依赖关系

- Spring Boot Starter Quartz
- TransmittableThreadLocal
- UniLibs Common
- Jakarta Validation API
