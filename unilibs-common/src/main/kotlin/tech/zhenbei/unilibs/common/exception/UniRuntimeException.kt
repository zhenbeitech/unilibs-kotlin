package tech.zhenbei.unilibs.common.exception

import org.springframework.http.HttpStatus

/**
 * 统一运行时异常类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码中isBusinessException方法实现冗余
 * 2. ❌ 使用Integer包装类型，增加空指针风险  
 * 3. ✅ 改进：简化设计，通过构造函数参数控制业务异常标识
 * 4. ✅ 改进：使用Int替代Integer，更安全高效
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：改抛 tech.zhenbei.unilibs.rest.problem.ProblemException" +
        "（如 ProblemException.internal()）；删除于后续清理批执行",
)
class UniRuntimeException : UniAbstractException {

    constructor(httpStatus: HttpStatus, code: Int, message: String) : super(
        httpStatus, code, message, false
    )

    constructor(httpStatus: HttpStatus, message: String) : super(
        httpStatus, httpStatus.value(), message, false
    )

    constructor(httpStatus: HttpStatus, message: String, cause: Throwable) : super(
        httpStatus, message, cause
    )

    constructor(code: Int, message: String) : super(
        HttpStatus.INTERNAL_SERVER_ERROR, code, message, false
    )

    constructor(message: String) : super(
        HttpStatus.INTERNAL_SERVER_ERROR,
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        message,
        false
    )

    constructor() : super(
        HttpStatus.INTERNAL_SERVER_ERROR,
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        HttpStatus.INTERNAL_SERVER_ERROR.name,
        false
    )

    constructor(cause: Throwable) : super(
        HttpStatus.INTERNAL_SERVER_ERROR,
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        cause.message ?: "运行时异常",
        false
    ) {
        initCause(cause)
    }
}
