package tech.zhenbei.unilibs.web.property

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * AsyncThreadPoolProperties
 * 
 * 异步线程池配置属性
 * 使用 unilibs 命名空间避免与 Spring Boot 官方配置冲突
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ConfigurationProperties(prefix = "unilibs.async-thread-pool")
data class AsyncThreadPoolProperties(
    /**
     * 是否启动异步线程池，默认 false
     */
    var enable: Boolean = false,

    /**
     * 核心线程数,默认：Java虚拟机可用线程数
     */
    var corePoolSize: Int? = null,

    /**
     * 线程池最大线程数,默认：40000
     */
    var maxPoolSize: Int? = null,

    /**
     * 线程队列最大线程数,默认：80000
     */
    var queueCapacity: Int? = null,

    /**
     * 线程池中线程最大空闲时间，默认：60，单位：秒
     */
    var keepAliveSeconds: Int = 60,

    /**
     * 核心线程是否允许超时，默认false
     */
    var allowCoreThreadTimeOut: Boolean = false,

    /**
     * IOC容器关闭时是否阻塞等待剩余的任务执行完成，默认:false（必须设置setAwaitTerminationSeconds）
     */
    var waitForTasksToCompleteOnShutdown: Boolean = false,

    /**
     * 阻塞IOC容器关闭的时间，默认：10秒（必须设置setWaitForTasksToCompleteOnShutdown）
     */
    var awaitTerminationSeconds: Int = 10,

    /**
     * 自定义线程名前缀，默认：Async-ThreadPool-
     */
    var threadNamePrefix: String? = null
)