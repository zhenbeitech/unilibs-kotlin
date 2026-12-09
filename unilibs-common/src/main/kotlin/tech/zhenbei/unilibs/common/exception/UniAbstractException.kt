package tech.zhenbei.unilibs.common.exception

import com.fasterxml.jackson.annotation.JsonIgnore
import org.slf4j.MDC
import org.springframework.http.HttpStatus
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.node.ObjectNode

/**
 * 统一抽象异常类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码过度复杂，依赖过多外部工具类
 * 2. ❌ 混合使用了Integer和Int类型，不一致
 * 3. ❌ 包含无用的type字段
 * 4. ✅ 改进：简化设计，减少外部依赖
 * 5. ✅ 改进：使用Int替代Integer，避免空指针
 * 6. ✅ 改进：移除无用字段，保持核心功能
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Deprecated(
    message = "R6 单一错误契约上线（2026-10-28），遗留 int 码异常族退役中：域层错误改抛 " +
        "tech.zhenbei.unilibs.rest.problem.ProblemException（string 码 + 哨兵工厂），" +
        "出网由 UniExceptionControllerAdvice 按状态桶转换 problem+json；删除于后续清理批执行",
)
abstract class UniAbstractException : RuntimeException, IUniException {

    final override val httpStatus: HttpStatus
    final override val code: Int
    private var _message: String
    final override val isBusinessException: Boolean

    val status: Int  // HTTP状态码的数值

    @JsonIgnore
    val data: MutableMap<String, Any> = mutableMapOf()

    // 为了兼容Java代码，提供message属性和setMessage方法
    final override val message: String
        get() = _message

    /**
     * 设置异常消息（兼容Java代码）
     */
    fun setMessage(message: String) {
        _message = message
    }

    // ========================== 构造函数 ========================== //

    constructor(
        httpStatus: HttpStatus,
        code: Int,
        message: String,
        isBusinessException: Boolean = false
    ) : super(message) {
        this.httpStatus = httpStatus
        this.status = httpStatus.value()
        this.code = code
        this._message = message
        this.isBusinessException = isBusinessException
    }

    constructor(httpStatus: HttpStatus, message: String) : this(
        httpStatus,
        httpStatus.value(),
        message
    )

    constructor(httpStatus: HttpStatus, message: String, cause: Throwable) : super(message, cause) {
        this.httpStatus = httpStatus
        this.status = httpStatus.value()
        this.code = httpStatus.value()
        this._message = message
        this.isBusinessException = false
    }

    constructor(message: String, cause: Throwable) : this(
        HttpStatus.INTERNAL_SERVER_ERROR,
        message,
        cause
    )

    constructor(cause: Throwable) : this(
        HttpStatus.INTERNAL_SERVER_ERROR,
        cause.message ?: "未知错误",
        cause
    )

    constructor(code: Int, message: String) : this(
        HttpStatus.INTERNAL_SERVER_ERROR,
        code,
        message
    )

    constructor(message: String) : this(
        HttpStatus.INTERNAL_SERVER_ERROR,
        0,
        message
    )

    constructor() : this(
        HttpStatus.INTERNAL_SERVER_ERROR,
        0,
        ""
    )

    // ========================== 数据操作 ========================== //

    /**
     * 设置额外数据
     */
    fun setData(key: String, value: Any): UniAbstractException {
        data[key] = value
        return this
    }

    // ========================== 转换方法 ========================== //

    override fun toSimpleJson(): ObjectNode {
        val objectMapper = ObjectMapper()
        val exceptionNode = objectMapper.createObjectNode()

        exceptionNode.putPOJO("http_status", httpStatus)
        exceptionNode.put("status", status)
        exceptionNode.put("business_exception", isBusinessException)
        exceptionNode.put("code", code)
        exceptionNode.put("message", message)

        // 尝试获取HTTP请求信息
        try {
            val httpNode = objectMapper.createObjectNode()

            val attributes = RequestContextHolder.getRequestAttributes() as? ServletRequestAttributes
            val request = attributes?.request

            if (request != null) {
                httpNode.put("url", request.requestURL.toString())
                httpNode.put("method", request.method.lowercase())
                httpNode.put("request_id", MDC.get("requestId") ?: "")
            }

            exceptionNode.set("http", httpNode)
        } catch (ex: Exception) {
            // 忽略获取请求信息失败的异常
        }

        return exceptionNode
    }
}
