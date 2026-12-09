package tech.zhenbei.unilibs.common.exception.constant

import org.springframework.http.HttpStatus
import tech.zhenbei.unilibs.common.exception.ErrorCode

/**
 * 全局错误码常量
 * 0-999 系统异常编码保留
 * 
 * 一般情况下，使用 HTTP 响应状态码 https://developer.mozilla.org/zh-CN/docs/Web/HTTP/Status
 * 虽然说，HTTP 响应状态码作为业务使用表达能力偏弱，但是使用在系统层面还是非常不错的
 * 比较特殊的是，因为之前一直使用 0 作为成功，就不使用 200 啦。
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码使用interface定义常量，不符合现代最佳实践
 * 2. ✅ 改进：使用object定义常量，更符合Kotlin习惯
 * 3. ✅ 错误码设计合理，与HTTP状态码对应
 * 
 * @author zhenbei.tech
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：改用 tech.zhenbei.unilibs.rest.problem.ProblemCodes" +
        "（string 码标准码表；业务码经 ProblemRegistry.registerProblem 注册）；删除于后续清理批执行",
)
object GlobalErrorCodeConstants {

    @JvmField
    val SUCCESS = ErrorCode(HttpStatus.OK, "成功")

    // ========== 客户端错误段 ==========

    @JvmField
    val BAD_REQUEST = ErrorCode(HttpStatus.BAD_REQUEST, "请求参数不正确")

    @JvmField
    val UNAUTHORIZED = ErrorCode(HttpStatus.UNAUTHORIZED, "账号未登录")

    @JvmField
    val FORBIDDEN = ErrorCode(HttpStatus.FORBIDDEN, "没有该操作权限")

    @JvmField
    val NOT_FOUND = ErrorCode(HttpStatus.NOT_FOUND, "请求未找到")

    @JvmField
    val METHOD_NOT_ALLOWED = ErrorCode(HttpStatus.METHOD_NOT_ALLOWED, "请求方法不正确")

    @JvmField
    val LOCKED = ErrorCode(HttpStatus.LOCKED, "请求失败，请稍后重试") // 并发请求，不允许

    @JvmField
    val TOO_MANY_REQUESTS = ErrorCode(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试")

    // ========== 服务端错误段 ==========

    @JvmField
    val INTERNAL_SERVER_ERROR = ErrorCode(HttpStatus.INTERNAL_SERVER_ERROR, "系统异常")

    @JvmField
    val NOT_IMPLEMENTED = ErrorCode(HttpStatus.NOT_IMPLEMENTED, "功能未实现/未开启")

    // ========== 自定义错误段（已注释，不推荐使用非标准状态码）==========

    // val REPEATED_REQUESTS = ErrorCode(HttpStatus.valueOf(900), "重复请求，请稍后重试") // 重复请求
    // val DEMO_DENY = ErrorCode(HttpStatus.valueOf(901), "演示模式，禁止写操作")
    // val UNKNOWN = ErrorCode(HttpStatus.valueOf(999), "未知错误")
}
