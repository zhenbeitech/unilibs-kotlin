package tech.zhenbei.unilibs.common.constant

/**
 * HTTP 请求头常量
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java使用interface定义常量，不符合现代最佳实践
 * 2. ❌ AUTHORIZATION_BASIC_ 和 AUTHORIZATION_BEARER_ 命名不规范（尾部下划线）
 * 3. ⚠️  缺少常见的HTTP头常量如User-Agent、Accept等
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object HttpHeaderConstant {

    // Content-Type 相关
    const val CONTENT_TYPE_JSON = "application/json;charset=UTF-8"

    // 认证相关
    const val AUTHORIZATION = "Authorization"
    const val AUTHORIZATION_BASIC = "Basic"
    const val AUTHORIZATION_BASIC_PREFIX = "Basic "  // 改进：重命名为更清晰的名称
    const val AUTHORIZATION_BEARER = "Bearer"
    const val AUTHORIZATION_BEARER_PREFIX = "Bearer "  // 改进：重命名为更清晰的名称

    // 链路追踪相关
    const val REQUEST_ID = "X-Request-ID"
    const val RESPONSE_ID = "X-Response-ID"

    // 代理相关
    const val FORWARDED_FOR = "X-Forwarded-For"
}
