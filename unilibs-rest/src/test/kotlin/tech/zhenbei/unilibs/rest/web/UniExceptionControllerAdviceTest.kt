package tech.zhenbei.unilibs.rest.web

import jakarta.servlet.http.HttpServletRequest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.beans.BeanWrapper
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.core.MethodParameter
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.resource.NoResourceFoundException
import tech.zhenbei.unilibs.common.exception.UniBusinessException
import tech.zhenbei.unilibs.rest.problem.ProblemCodes
import tech.zhenbei.unilibs.rest.problem.ProblemException
import tech.zhenbei.unilibs.rest.problem.ProblemRegistry
import tech.zhenbei.unilibs.rest.problem.UpstreamInfo
import java.util.Locale

/**
 * 统一出口（R6 problem+json 单一契约）映射面锁：信封 wire、状态网关、遗留
 * int 码适配、errors[] 批量校验、405 Allow 头、语言协商、trace 接线、兜底
 * 不泄漏内部文本。
 */
class UniExceptionControllerAdviceTest {

    private val advice = UniExceptionControllerAdvice()

    @BeforeEach
    fun setUp() {
        Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
    }

    @AfterEach
    fun tearDown() {
        MDC.clear()
        ProblemRegistry.resetForTests()
    }

    private fun request(uri: String = "/api/v1/staffs", lang: Pair<String, String>? = null): MockHttpServletRequest {
        val req = MockHttpServletRequest("GET", uri)
        if (lang != null) req.addHeader(lang.first, lang.second)
        return req
    }

    // ========== ProblemException 主路径 ==========

    @Test
    fun `problem exception assembles envelope from catalog with headers`() {
        MDC.put("requestId", "req-42")
        val resp = advice.handleProblem(ProblemException.notFound(), request())

        assertThat(resp.statusCode.value()).isEqualTo(404)
        assertThat(resp.headers.contentType)
            .isEqualTo(MediaType.parseMediaType("application/problem+json"))
        assertThat(resp.headers.getFirst("X-Trace-Id")).isEqualTo("req-42")
        assertThat(resp.headers.getFirst("Content-Language")).isEqualTo("zh")
        val body = resp.body!!
        assertThat(body.code).isEqualTo(ProblemCodes.NOT_FOUND)
        assertThat(body.status).isEqualTo(404)
        assertThat(body.type).isEqualTo("/errors/not-found")
        assertThat(body.title).isEqualTo("目标不存在")
        assertThat(body.detail).isEqualTo("请求的目标不存在或已失效")
        assertThat(body.instance).isEqualTo("/api/v1/staffs#req-42")
        assertThat(body.traceId).isEqualTo("req-42")
        assertThat(body.timestamp).isNotNull()
    }

    @Test
    fun `problem exception carries dynamic detail upstream and debug`() {
        val resp = advice.handleProblem(
            ProblemException(
                ProblemCodes.UPSTREAM_TIMEOUT,
                detail = "合作方查询超时",
                debug = "connect timeout after 3s",
                upstream = UpstreamInfo("partner:detail", 504),
            ),
            request(),
        )
        assertThat(resp.statusCode.value()).isEqualTo(504)
        val body = resp.body!!
        assertThat(body.detail).isEqualTo("合作方查询超时")
        assertThat(body.debug).isEqualTo("connect timeout after 3s")
        assertThat(body.upstream!!.provider).isEqualTo("partner:detail")
        assertThat(body.upstream!!.httpStatus).isEqualTo(504)
    }

    @Test
    fun `negotiates language from explicit param then accept-language`() {
        val byParam = request().apply { setParameter("lang", "en") }
        assertThat(advice.handleProblem(ProblemException.notFound(), byParam).body!!.detail)
            .isEqualTo("the requested target does not exist or is no longer available")

        val byHeader = request(lang = "Accept-Language" to "en;q=0.9,zh;q=0.8")
        assertThat(advice.handleProblem(ProblemException.notFound(), byHeader).body!!.title)
            .isEqualTo("not found")

        // 头缺席回缺省 zh；响应回显 Content-Language
        assertThat(advice.handleProblem(ProblemException.notFound(), request()).headers.getFirst("Content-Language"))
            .isEqualTo("zh")
    }

    // ========== 遗留 int 码异常族（退役适配层） ==========

    @Test
    @Suppress("DEPRECATION") // 守卫对象是已废弃遗留族，适配层转换语义的守卫测试
    fun `legacy uni exception converts by status bucket with msg into debug`() {
        val resp = advice.handleUniException(
            UniBusinessException(HttpStatus.CONFLICT, 40901, "该绑定已存在"),
            request(),
        )
        assertThat(resp.statusCode.value()).isEqualTo(409)
        val body = resp.body!!
        assertThat(body.code).isEqualTo(ProblemCodes.CONFLICT) // 状态桶缺省码
        assertThat(body.debug).isEqualTo("该绑定已存在") // 原始文案落 debug
        assertThat(body.detail).isEqualTo("请求与当前资源状态冲突") // 目录文案管用户提示
    }

    @Test
    fun `response status exception maps bucket with reason in debug`() {
        val resp = advice.handleResponseStatus(
            ResponseStatusException(HttpStatus.CONFLICT, "已被绑定"),
            request(),
        )
        assertThat(resp.statusCode.value()).isEqualTo(409)
        assertThat(resp.body!!.code).isEqualTo(ProblemCodes.CONFLICT)
        assertThat(resp.body!!.debug).isEqualTo("已被绑定")
    }

    // ========== §八.3/§八.6/§八.7/§七 映射面 ==========

    @Test
    fun `no such element maps to 404 not_found`() {
        val resp = advice.handleNoSuchElement(NoSuchElementException("staff 404"), request())
        assertThat(resp.statusCode.value()).isEqualTo(404)
        assertThat(resp.body!!.code).isEqualTo(ProblemCodes.NOT_FOUND)
        assertThat(resp.body!!.debug).isEqualTo("staff 404")
    }

    @Test
    fun `unreadable body maps to bad_request with root cause in debug`() {
        val cause = RuntimeException("Unknown enum code 'WEIRD'")
        val ex = HttpMessageNotReadableException(
            "JSON parse error", cause,
            org.springframework.mock.http.MockHttpInputMessage(ByteArray(0)),
        )
        val resp = advice.handleNotReadable(ex, request())
        assertThat(resp.statusCode.value()).isEqualTo(400)
        assertThat(resp.body!!.code).isEqualTo(ProblemCodes.BAD_REQUEST)
        assertThat(resp.body!!.debug).isEqualTo("Unknown enum code 'WEIRD'")
    }

    @Test
    fun `missing parameter maps to param_missing`() {
        val ex = MissingServletRequestParameterException("enterprise_uuid", "String")
        val resp = advice.handleMissingParam(ex, request())
        assertThat(resp.statusCode.value()).isEqualTo(400)
        assertThat(resp.body!!.code).isEqualTo(ProblemCodes.PARAM_MISSING)
        assertThat(resp.body!!.debug).contains("enterprise_uuid")
    }

    @Test
    fun `validation failure collects all field errors as json pointers`() {
        val target = FormSample()
        val bindingResult = BeanPropertyBindingResult(target, "formSample")
        bindingResult.rejectValue("contactName", "NotBlank", "联系人不能为空")
        bindingResult.rejectValue("guests[0].idCard", "Pattern", "证件号格式不正确")
        val ex = MethodArgumentNotValidException(methodParameter(), bindingResult)

        val resp = advice.handleValidation(ex, request())
        assertThat(resp.statusCode.value()).isEqualTo(400)
        assertThat(resp.body!!.code).isEqualTo(ProblemCodes.BAD_REQUEST)
        val errors = resp.body!!.errors!!
        assertThat(errors).hasSize(2)
        assertThat(errors[0].pointer).isEqualTo("/contact_name")
        assertThat(errors[0].code).isEqualTo("notblank")
        assertThat(errors[1].pointer).isEqualTo("/guests/0/id_card")
    }

    @Test
    fun `method not supported maps 405 with allow header`() {
        val ex = HttpRequestMethodNotSupportedException("DELETE", listOf("GET", "POST"))
        val resp = advice.handleMethodNotSupported(ex, request())
        assertThat(resp.statusCode.value()).isEqualTo(405)
        assertThat(resp.body!!.code).isEqualTo(ProblemCodes.METHOD_NOT_ALLOWED)
        assertThat(resp.headers.getFirst("Allow")).isEqualTo("GET, POST")
        assertThat(resp.body!!.debug).contains("DELETE")
    }

    @Test
    fun `unknown resource maps to 404 not_found`() {
        val resp = advice.handleNoResource(
            NoResourceFoundException(HttpMethod.valueOf("GET"), "/api/v1/staffs/logo.png", "logo.png"),
            request(),
        )
        assertThat(resp.statusCode.value()).isEqualTo(404)
        assertThat(resp.body!!.code).isEqualTo(ProblemCodes.NOT_FOUND)
    }

    @Test
    fun `fallback exception hides internals and logs`() {
        val resp = advice.handleFallback(IllegalStateException("db password is hunter2"), request())
        assertThat(resp.statusCode.value()).isEqualTo(500)
        val body = resp.body!!
        assertThat(body.code).isEqualTo(ProblemCodes.INTERNAL)
        assertThat(body.debug).isEmpty() // 不泄漏内部错误文本
        assertThat(body.detail).isEqualTo("服务内部错误，请稍后重试")
    }

    @Test
    fun `registered business code drives status through the exit`() {
        ProblemRegistry.registerProblem(
            "capability_disabled", 409,
            tech.zhenbei.unilibs.rest.problem.Bilingual("能力未开通", "capability disabled"),
            tech.zhenbei.unilibs.rest.problem.Bilingual("该能力未对本企业开通", "not enabled"),
        )
        val resp = advice.handleProblem(ProblemException("capability_disabled"), request())
        assertThat(resp.statusCode.value()).isEqualTo(409)
        assertThat(resp.body!!.code).isEqualTo("capability_disabled")
        assertThat(resp.body!!.title).isEqualTo("能力未开通")
    }

    // ========== fixtures ==========

    class FormSample {
        var contactName: String? = null
        var guests: List<Guest>? = null
    }

    class Guest {
        var idCard: String? = null
    }

    private fun methodParameter(): MethodParameter {
        val method = Holder::class.java.getDeclaredMethod("handler", HttpServletRequest::class.java)
        return MethodParameter(method, 0)
    }

    private class Holder {
        @Suppress("unused")
        fun handler(request: HttpServletRequest) = Unit
    }
}
