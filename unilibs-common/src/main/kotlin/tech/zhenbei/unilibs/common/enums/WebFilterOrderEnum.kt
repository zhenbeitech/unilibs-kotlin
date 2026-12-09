package tech.zhenbei.unilibs.common.enums

/**
 * Web 过滤器顺序的枚举类，保证过滤器按照符合我们的预期
 * 
 * 每个 starter 都需要用到该工具类，所以放到 common 模块下的 enums 包下
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码使用interface定义常量，不符合现代最佳实践
 * 2. ✅ 改进：使用object定义常量，更符合Kotlin习惯
 * 3. ✅ 过滤器顺序设计合理，考虑了依赖关系
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object WebFilterOrderEnum {

    /**
     * CORS 过滤器 - 最高优先级
     */
    const val CORS_FILTER = Int.MIN_VALUE

    /**
     * 链路追踪过滤器
     */
    const val TRACE_FILTER = CORS_FILTER + 1

    /**
     * 请求体缓存过滤器
     */
    const val REQUEST_BODY_CACHE_FILTER = Int.MIN_VALUE + 500

    /**
     * 租户上下文过滤器 - 需要保证在 ApiAccessLogFilter 前面
     * OrderedRequestContextFilter 默认为 -105，用于国际化上下文等等
     */
    const val TENANT_CONTEXT_FILTER = -104

    /**
     * API 访问日志过滤器 - 需要保证在 RequestBodyCacheFilter 后面
     */
    const val API_ACCESS_LOG_FILTER = -103

    /**
     * XSS 过滤器 - 需要保证在 RequestBodyCacheFilter 后面
     */
    const val XSS_FILTER = -102

    /**
     * 租户安全过滤器 - 需要保证在 Spring Security 过滤器后面
     * Spring Security Filter 默认为 -100，可见 org.springframework.boot.autoconfigure.security.SecurityProperties 配置属性类
     */
    const val TENANT_SECURITY_FILTER = -99

    /**
     * Flowable 过滤器 - 需要保证在 Spring Security 过滤后面
     */
    const val FLOWABLE_FILTER = -98

    /**
     * 演示过滤器 - 最低优先级
     */
    const val DEMO_FILTER = Int.MAX_VALUE
}
