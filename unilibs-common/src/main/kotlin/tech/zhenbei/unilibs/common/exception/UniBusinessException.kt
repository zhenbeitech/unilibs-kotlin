package tech.zhenbei.unilibs.common.exception

import org.springframework.http.HttpStatus

/**
 * 统一业务异常类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码中业务异常标识设计冗余
 * 2. ❌ 使用Integer包装类型，增加空指针风险
 * 3. ✅ 改进：简化设计，通过构造函数参数控制业务异常标识
 * 4. ✅ 改进：使用Int替代Integer，更安全高效
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 退役中（2026-10-28 标废弃）：改抛 tech.zhenbei.unilibs.rest.problem.ProblemException" +
        "（哨兵工厂如 ProblemException.conflict()，业务码经 ProblemRegistry.registerProblem 注册）；" +
        "删除于后续清理批执行",
)
class UniBusinessException : UniAbstractException {

    constructor(httpStatus: HttpStatus, code: Int, message: String) : super(
        httpStatus, code, message, true
    )

    constructor(httpStatus: HttpStatus, message: String) : super(
        httpStatus, httpStatus.value(), message, true
    )

    constructor(code: Int, message: String) : super(
        HttpStatus.INTERNAL_SERVER_ERROR, code, message, true
    )

    constructor(message: String) : super(
        HttpStatus.INTERNAL_SERVER_ERROR,
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        message,
        true
    )

    constructor() : super(
        HttpStatus.INTERNAL_SERVER_ERROR,
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        HttpStatus.INTERNAL_SERVER_ERROR.name,
        true
    )

    constructor(cause: Throwable) : super(
        HttpStatus.INTERNAL_SERVER_ERROR,
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        cause.message ?: "业务异常",
        true
    ) {
        initCause(cause)
    }
}
