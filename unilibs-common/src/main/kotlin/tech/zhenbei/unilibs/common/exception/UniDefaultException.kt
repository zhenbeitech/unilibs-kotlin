package tech.zhenbei.unilibs.common.exception

import org.springframework.http.HttpStatus

/**
 * 统一默认异常类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码没有明确这个异常的特殊用途，与UniRuntimeException功能重叠
 * 2. ❌ 使用Integer包装类型，增加空指针风险
 * 3. ✅ 改进：使用Int替代Integer，更安全高效
 * 4. ⚠️  建议明确该异常类的使用场景，或考虑合并到其他异常类
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：改抛 tech.zhenbei.unilibs.rest.problem.ProblemException" +
        "（如 ProblemException.internal()）；删除于后续清理批执行",
)
class UniDefaultException : UniAbstractException {

    constructor(httpStatus: HttpStatus, code: Int, message: String) : super(
        httpStatus, code, message, false
    )

    constructor(httpStatus: HttpStatus, message: String) : super(
        httpStatus, message
    )

    constructor(code: Int, message: String) : super(
        code, message
    )

    constructor(message: String) : super(message)

    constructor() : super()

    constructor(cause: Throwable) : super(cause)
}
