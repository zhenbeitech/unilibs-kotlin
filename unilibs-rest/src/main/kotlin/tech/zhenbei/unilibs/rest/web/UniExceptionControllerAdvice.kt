package tech.zhenbei.unilibs.rest.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.slf4j.MDC
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.NoHandlerFoundException
import org.springframework.web.servlet.resource.NoResourceFoundException
import tech.zhenbei.unilibs.common.exception.UniAbstractException
import tech.zhenbei.unilibs.rest.problem.FieldError
import tech.zhenbei.unilibs.rest.problem.Problem
import tech.zhenbei.unilibs.rest.problem.ProblemCodes
import tech.zhenbei.unilibs.rest.problem.ProblemException
import tech.zhenbei.unilibs.rest.problem.ProblemRegistry
import tech.zhenbei.unilibs.rest.problem.UpstreamInfo
import tech.zhenbei.unilibs.rest.problem.negotiateLang
import java.time.Instant

/**
 * 业务异常 → HTTP 响应的唯一出口（REST_API_STANDARD §八.1；自 unilibs-common
 * 归位 unilibs-rest 并按 R6 重写——2026-10-28）。
 *
 * 错误体全局唯一 problem+json（RFC 9457，§八.2/§八.10）：`status` 管传输、
 * string `code` 管业务分类（程序判断唯一依据），title/detail 随语言协商
 * （`?lang=` > Accept-Language > zh），原始技术文案落 `debug`，trace 关联
 * MDC requestId（`trace_id` + `X-Trace-Id` 头 + `instance` 路径#trace_id）。
 * 旧 `{code:int, msg}` 形态自此退役；遗留 `UniAbstractException` 按状态桶
 * 自动转换出网（msg 落 debug，Kotlin 渐进迁移策略：遗留族留原地（Go 侧适配层已全删，终态见 go 第四批））——存量
 * 域代码渐进迁移到 [ProblemException]，删除遗留异常族是后续清理批。
 *
 * 映射面（§八.3 四类为底，R6 批扩全覆盖，消灭 Boot 默认错误体分叉）：
 * ProblemException → statusForCode(code)；UniAbstractException → 状态桶；
 * ResponseStatusException → 状态桶 + reason 落 debug；
 * HttpMessageNotReadableException → bad_request + 根因落 debug；
 * NoSuchElementException → not_found（resolve*、orElseThrow 约定）；
 * 缺参/类型不匹配/校验失败 → param_missing/bad_request（校验带 `errors[]`
 * 字段明细，JSON Pointer）；405 → method_not_allowed + Allow 头；
 * 未知路径 → not_found；其余异常兜底 internal（不泄漏内部文本，堆栈进日志）。
 *
 * 本类**不自动装配**：库不注册任何 auto-configuration，宿主显式 @Import 或
 * 组件扫描引入，避免与宿主自有 advice 双注册（§八.1 全仓唯一出口）。
 */
@RestControllerAdvice
class UniExceptionControllerAdvice {

    /** 出口统一装配：语言协商 → 双语文案 → 信封 → 头回显（problem+json 恒定）。 */
    private fun respond(
        request: HttpServletRequest,
        code: String,
        detail: String? = null,
        debug: String? = null,
        upstream: UpstreamInfo? = null,
        fieldErrors: List<FieldError>? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): ResponseEntity<Problem> {
        val lang = negotiateLang(request.getParameter("lang"), request.getHeader("Accept-Language"))
        val traceId = MDC.get("requestId")
        val status = HttpStatus.resolve(ProblemRegistry.statusForCode(code)) ?: HttpStatus.INTERNAL_SERVER_ERROR
        val body = Problem(
            type = ProblemRegistry.typeOf(code),
            title = ProblemRegistry.problemTitle(code, lang) ?: code,
            status = status.value(),
            // 永不空 detail 链：动态文案 > 码表目录文案 > code 字面量
            detail = detail?.takeIf { it.isNotBlank() }
                ?: ProblemRegistry.problemDetail(code, lang)
                ?: code,
            instance = traceId?.let { "${request.requestURI}#$it" },
            code = code,
            timestamp = Instant.now(),
            traceId = traceId,
            upstream = upstream,
            errors = fieldErrors,
            debug = debug ?: "",
        )
        return ResponseEntity.status(status)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .apply {
                traceId?.let { header("X-Trace-Id", it) }
                header("Content-Language", lang.wire)
                extraHeaders.forEach { (k, v) -> header(k, v) }
            }
            .body(body)
    }

    /**
     * JSON Pointer（RFC 6901）字段路径，指向请求体 wire 名（§五.2 snake_case）：
     * `guests[0].idCard` → `/guests/0/id_card`——camelCase 归一 snake_case、
     * RFC 6901 保留字（`~`/`/`）转义、数组下标展开为路径段。
     */
    private fun pointerOf(field: String): String = field.split('.')
        .joinToString("/") { segment ->
            segment.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
                .lowercase()
                .replace("~", "~0")
                .replace("/", "~1")
                .replace(Regex("\\[(\\d+)]")) { "/" + it.groupValues[1] }
        }
        .let { if (it.startsWith("/")) it else "/$it" }

    // ========== R6 单一契约的主路径 ==========

    @ExceptionHandler(ProblemException::class)
    fun handleProblem(ex: ProblemException, request: HttpServletRequest): ResponseEntity<Problem> =
        respond(request, ex.code, detail = ex.detail, debug = ex.debug, upstream = ex.upstream, fieldErrors = ex.fieldErrors)

    // ========== 遗留 int 码异常族（R6 前形态，退役适配层） ==========
    // 本 handler 刻意引用已废弃遗留族（台账：渐进迁移适配层，删除随清理批），豁免废弃告警

    @Suppress("DEPRECATION")
    @ExceptionHandler(UniAbstractException::class)
    fun handleUniException(ex: UniAbstractException, request: HttpServletRequest): ResponseEntity<Problem> =
        respond(request, ProblemRegistry.defaultCodeForStatus(ex.status), debug = ex.message)

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatus(ex: ResponseStatusException, request: HttpServletRequest): ResponseEntity<Problem> =
        respond(
            request,
            ProblemRegistry.defaultCodeForStatus(ex.statusCode.value()),
            debug = ex.reason ?: ex.statusCode.toString(),
        )

    // ========== §八.3 四类（R6 形态） ==========

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleNotReadable(ex: HttpMessageNotReadableException, request: HttpServletRequest): ResponseEntity<Problem> =
        respond(request, ProblemCodes.BAD_REQUEST, debug = rootCauseMessage(ex))

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNoSuchElement(ex: NoSuchElementException, request: HttpServletRequest): ResponseEntity<Problem> =
        respond(request, ProblemCodes.NOT_FOUND, debug = ex.message)

    // ========== 参数类（§八.6）与字段级校验（§八.7，errors[] 批量语义） ==========

    @ExceptionHandler(MissingServletRequestParameterException::class)
    fun handleMissingParam(
        ex: MissingServletRequestParameterException,
        request: HttpServletRequest,
    ): ResponseEntity<Problem> =
        respond(request, ProblemCodes.PARAM_MISSING, debug = "missing parameter: ${ex.parameterName}")

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(
        ex: MethodArgumentTypeMismatchException,
        request: HttpServletRequest,
    ): ResponseEntity<Problem> =
        respond(
            request,
            ProblemCodes.BAD_REQUEST,
            debug = "parameter '${ex.name}' expects ${ex.requiredType?.simpleName ?: "compatible type"}",
        )

    /** multipart 超限 → 413（否则落进兜底 500；原走 MVC 内建 413，R6 批收编单一契约）。 */
    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleMaxUploadSize(
        ex: MaxUploadSizeExceededException,
        request: HttpServletRequest,
    ): ResponseEntity<Problem> =
        respond(request, ProblemCodes.PAYLOAD_TOO_LARGE, debug = ex.message)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException, request: HttpServletRequest): ResponseEntity<Problem> {
        val fieldErrors = ex.bindingResult.fieldErrors.map {
            FieldError(
                pointer = pointerOf(it.field),
                code = it.code?.lowercase() ?: "invalid",
                message = it.defaultMessage ?: "",
            )
        }
        return respond(request, ProblemCodes.BAD_REQUEST, fieldErrors = fieldErrors)
    }

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleMethodValidation(
        ex: HandlerMethodValidationException,
        request: HttpServletRequest,
    ): ResponseEntity<Problem> =
        respond(request, ProblemCodes.BAD_REQUEST, debug = ex.message)

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(
        ex: ConstraintViolationException,
        request: HttpServletRequest,
    ): ResponseEntity<Problem> {
        val fieldErrors = ex.constraintViolations.map {
            FieldError(
                pointer = pointerOf(it.propertyPath.toString()),
                code = it.constraintDescriptor?.annotation?.annotationClass?.simpleName?.lowercase()
                    ?: "invalid",
                message = it.message,
            )
        }
        return respond(request, ProblemCodes.BAD_REQUEST, fieldErrors = fieldErrors)
    }

    // ========== 路由级（§七：4xx 必须带可消费的 JSON 错误体） ==========

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotSupported(
        ex: HttpRequestMethodNotSupportedException,
        request: HttpServletRequest,
    ): ResponseEntity<Problem> {
        val allow = ex.supportedMethods?.joinToString(", ") ?: ""
        return respond(
            request,
            ProblemCodes.METHOD_NOT_ALLOWED,
            debug = "method '${ex.method}' not supported" + if (allow.isNotEmpty()) "; allowed: $allow" else "",
            extraHeaders = if (allow.isNotEmpty()) mapOf("Allow" to allow) else emptyMap(),
        )
    }

    @ExceptionHandler(NoHandlerFoundException::class)
    fun handleNoHandler(ex: NoHandlerFoundException, request: HttpServletRequest): ResponseEntity<Problem> =
        respond(request, ProblemCodes.NOT_FOUND, debug = "no handler for ${ex.httpMethod} ${ex.requestURL}")

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResource(ex: NoResourceFoundException, request: HttpServletRequest): ResponseEntity<Problem> =
        respond(request, ProblemCodes.NOT_FOUND, debug = ex.message)

    // ========== 兜底（§八.8 未接住异常：消灭 Boot 默认错误体分叉） ==========

    @ExceptionHandler(Exception::class)
    fun handleFallback(ex: Exception, request: HttpServletRequest): ResponseEntity<Problem> {
        log.error("unhandled exception at {} {}", request.method, request.requestURI, ex)
        // 不泄漏内部错误文本（debug 留空）；排障靠日志 + trace 关联
        return respond(request, ProblemCodes.INTERNAL)
    }

    private fun rootCauseMessage(ex: HttpMessageNotReadableException): String {
        var t: Throwable? = ex.cause
        while (t != null) {
            if (t.message != null) return t.message!!
            t = t.cause
        }
        return ex.message ?: "unreadable request body"
    }

    private companion object {
        val log = LoggerFactory.getLogger(UniExceptionControllerAdvice::class.java)
    }
}
