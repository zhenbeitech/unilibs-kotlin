package tech.zhenbei.unilibs.common.constant

/**
 * HTTP 状态码常量
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java使用interface定义常量，不符合现代最佳实践
 * 2. ❌ 自定义了非标准状态码 WARN = 601，违反HTTP标准
 * 3. ⚠️  建议使用Spring的HttpStatus枚举替代手动定义
 * 4. ⚠️  缺少常用状态码如429(Too Many Requests)等
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：手写 int 状态码常量与 Spring HttpStatus 枚举重复且残缺 " +
        "（缺 429/406/423 等，problem 码表所需全在 ProblemRegistry）——改用 org.springframework.http.HttpStatus；" +
        "删除于后续清理批执行",
)
object HttpStatusConstant {

    // 成功状态码 2xx
    const val SUCCESS = 200
    const val CREATED = 201
    const val ACCEPTED = 202
    const val NO_CONTENT = 204

    // 重定向状态码 3xx
    const val MOVED_PERM = 301
    const val SEE_OTHER = 303
    const val NOT_MODIFIED = 304

    // 客户端错误状态码 4xx
    const val BAD_REQUEST = 400
    const val UNAUTHORIZED = 401
    const val FORBIDDEN = 403
    const val NOT_FOUND = 404
    const val BAD_METHOD = 405
    const val CONFLICT = 409
    const val UNSUPPORTED_TYPE = 415

    // 服务端错误状态码 5xx
    const val ERROR = 500
    const val NOT_IMPLEMENTED = 501

    // ❌ 自定义状态码（不推荐使用，违反HTTP标准）
    @Deprecated("自定义状态码，不符合HTTP标准，建议使用标准状态码")
    const val WARN = 601
}
