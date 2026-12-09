package tech.zhenbei.unilibs.rest.problem

/**
 * 域层错误的标准形态（R6 单一错误契约的 error 侧；对齐 unilibs-go/rest
 * problem Error）：域代码抛本异常携带机器码，web 包统一出口据码装配
 * problem+json 响应——[code] 是程序判别唯一依据，[detail] 是可选动态文案
 * （非空时覆盖码表目录文案；空 = 用目录双语文案）。
 *
 * 富上下文（upstream/errors/debug）可直接挂在本异常上——出口原样装配进信封
 * （Go 侧域层 Error 不带富上下文、直接走 WriteProblem 富出口；Kotlin 出口
 * 是唯一 advice，携带在异常上等价且不破唯一出口原则）。
 *
 * 业务语义的码不造工厂——装配期 [ProblemRegistry.registerProblem] 注册
 * （码表分层，见 [ProblemCodes]）。用例：
 *
 * ```kotlin
 * throw ProblemException(ProblemCodes.CONFLICT, detail = "库存不足")   // 动态 detail
 * throw ProblemException.notFound()                                   // 哨兵直用
 * throw ProblemException(ProblemCodes.UPSTREAM_TIMEOUT,
 *     upstream = UpstreamInfo("partner:detail", 504))                 // 富上下文
 * ```
 */
class ProblemException(
    val code: String,
    val detail: String? = null,
    val debug: String? = null,
    val upstream: UpstreamInfo? = null,
    val fieldErrors: List<FieldError>? = null,
) : RuntimeException(detail ?: code) {

    companion object {

        // 哨兵工厂全集（系统码表的管理/通用子集，对齐 §七/§八.10；上游故障族
        // 不出工厂——它们必配 upstream 上下文，直接构造本异常带上）。

        @JvmStatic @JvmOverloads
        fun badRequest(detail: String? = null) = ProblemException(ProblemCodes.BAD_REQUEST, detail)

        @JvmStatic @JvmOverloads
        fun paramMissing(detail: String? = null) = ProblemException(ProblemCodes.PARAM_MISSING, detail)

        @JvmStatic @JvmOverloads
        fun unauthorized(detail: String? = null) = ProblemException(ProblemCodes.UNAUTHORIZED, detail)

        @JvmStatic @JvmOverloads
        fun forbidden(detail: String? = null) = ProblemException(ProblemCodes.FORBIDDEN, detail)

        @JvmStatic @JvmOverloads
        fun notFound(detail: String? = null) = ProblemException(ProblemCodes.NOT_FOUND, detail)

        @JvmStatic @JvmOverloads
        fun methodNotAllowed(detail: String? = null) = ProblemException(ProblemCodes.METHOD_NOT_ALLOWED, detail)

        @JvmStatic @JvmOverloads
        fun conflict(detail: String? = null) = ProblemException(ProblemCodes.CONFLICT, detail)

        @JvmStatic @JvmOverloads
        fun locked(detail: String? = null) = ProblemException(ProblemCodes.LOCKED, detail)

        @JvmStatic @JvmOverloads
        fun tooManyRequests(detail: String? = null) = ProblemException(ProblemCodes.TOO_MANY_REQUESTS, detail)

        @JvmStatic @JvmOverloads
        fun notAcceptable(detail: String? = null) = ProblemException(ProblemCodes.NOT_ACCEPTABLE, detail)

        @JvmStatic @JvmOverloads
        fun internal(detail: String? = null) = ProblemException(ProblemCodes.INTERNAL, detail)

        @JvmStatic @JvmOverloads
        fun notImplemented(detail: String? = null) = ProblemException(ProblemCodes.NOT_IMPLEMENTED, detail)

        @JvmStatic @JvmOverloads
        fun serviceUnavailable(detail: String? = null) =
            ProblemException(ProblemCodes.SERVICE_UNAVAILABLE, detail)
    }
}
