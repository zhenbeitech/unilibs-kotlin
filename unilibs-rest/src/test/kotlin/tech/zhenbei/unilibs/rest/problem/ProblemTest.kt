package tech.zhenbei.unilibs.rest.problem

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import java.time.Instant

/**
 * R6 单一错误契约（problem+json）契约件锁：信封 wire 形状、码表状态网关、
 * 注册分层、系统码判别、语言协商 q 权重。
 */
class ProblemTest {

    private val mapper = JsonMapper.builder().findAndAddModules().build()

    @AfterEach
    fun resetRegistry() = ProblemRegistry.resetForTests()

    // ========== 信封 wire 形状 ==========

    @Test
    fun `envelope serializes rfc9457 five members plus family extensions`() {
        val json = mapper.writeValueAsString(
            Problem(
                type = "/errors/not-found",
                title = "目标不存在",
                status = 404,
                detail = "请求的目标不存在或已失效",
                instance = "/api/v1/staffs#abc123",
                code = "not_found",
                timestamp = Instant.parse("2026-10-28T00:00:00Z"),
                traceId = "abc123",
                debug = "staff 404",
            )
        )
        assertThat(json).contains("\"type\":\"/errors/not-found\"")
        assertThat(json).contains("\"title\":\"目标不存在\"")
        assertThat(json).contains("\"status\":404")
        assertThat(json).contains("\"detail\":")
        assertThat(json).contains("\"instance\":\"/api/v1/staffs#abc123\"")
        assertThat(json).contains("\"code\":\"not_found\"")
        assertThat(json).contains("\"timestamp\":\"2026-10-28T00:00:00Z\"")
        assertThat(json).contains("\"trace_id\":\"abc123\"")
        assertThat(json).contains("\"debug\":\"staff 404\"")
    }

    @Test
    fun `optional members absent when null`() {
        val json = mapper.writeValueAsString(
            Problem(
                type = "/errors/internal", title = "服务内部错误", status = 500,
                detail = "服务内部错误，请稍后重试", code = "internal",
                timestamp = Instant.EPOCH,
            )
        )
        assertThat(json).doesNotContain("\"instance\"")
        assertThat(json).doesNotContain("\"trace_id\"")
        assertThat(json).doesNotContain("\"upstream\"")
        assertThat(json).doesNotContain("\"errors\"")
    }

    @Test
    fun `upstream and field errors serialize family shapes`() {
        val json = mapper.writeValueAsString(
            Problem(
                type = "/errors/upstream-timeout", title = "上游超时", status = 504,
                detail = "上游响应超时，请稍后重试", code = "upstream_timeout",
                timestamp = Instant.EPOCH,
                upstream = UpstreamInfo("partner:detail", 504),
                errors = listOf(FieldError("/guests/0/id_card", "pattern", "证件号格式不正确")),
            )
        )
        assertThat(json).contains("\"upstream\":{\"provider\":\"partner:detail\",\"http_status\":504}")
        assertThat(json).contains("\"errors\":[{\"pointer\":\"/guests/0/id_card\",\"code\":\"pattern\"")
    }

    // ========== 状态网关映射 ==========

    @Test
    fun `standard code table maps status per gateway rules`() {
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.BAD_REQUEST)).isEqualTo(400)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.PARAM_MISSING)).isEqualTo(400)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UNSUPPORTED_URL)).isEqualTo(422)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UNAUTHORIZED)).isEqualTo(401)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.FORBIDDEN)).isEqualTo(403)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.NOT_FOUND)).isEqualTo(404)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.METHOD_NOT_ALLOWED)).isEqualTo(405)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.CONFLICT)).isEqualTo(409)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.LOCKED)).isEqualTo(423)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.TOO_MANY_REQUESTS)).isEqualTo(429)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.NOT_ACCEPTABLE)).isEqualTo(406)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.INTERNAL)).isEqualTo(500)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.NOT_IMPLEMENTED)).isEqualTo(501)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.SKELETON_NOT_WIRED)).isEqualTo(501)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.SERVICE_UNAVAILABLE)).isEqualTo(503)
        // 上游故障族细分：业务性失败 502、不可达+限流 503、超时 504
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UPSTREAM_NOT_FOUND)).isEqualTo(502)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UPSTREAM_AUTH_REQUIRED)).isEqualTo(502)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UPSTREAM_ANTI_BOT)).isEqualTo(502)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UPSTREAM_ERROR)).isEqualTo(502)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UPSTREAM_RATE_LIMITED)).isEqualTo(503)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UPSTREAM_UNAVAILABLE)).isEqualTo(503)
        assertThat(ProblemRegistry.statusForCode(ProblemCodes.UPSTREAM_TIMEOUT)).isEqualTo(504)
        // 未注册未知码兜底 502（网关原则）
        assertThat(ProblemRegistry.statusForCode("data_source_not_wired")).isEqualTo(502)
    }

    @Test
    fun `defaultCodeForStatus is the inverse by bucket representatives`() {
        assertThat(ProblemRegistry.defaultCodeForStatus(400)).isEqualTo(ProblemCodes.BAD_REQUEST)
        assertThat(ProblemRegistry.defaultCodeForStatus(422)).isEqualTo(ProblemCodes.UNSUPPORTED_URL)
        assertThat(ProblemRegistry.defaultCodeForStatus(501)).isEqualTo(ProblemCodes.SKELETON_NOT_WIRED)
        assertThat(ProblemRegistry.defaultCodeForStatus(502)).isEqualTo(ProblemCodes.UPSTREAM_ERROR)
        assertThat(ProblemRegistry.defaultCodeForStatus(503)).isEqualTo(ProblemCodes.UPSTREAM_UNAVAILABLE)
        assertThat(ProblemRegistry.defaultCodeForStatus(504)).isEqualTo(ProblemCodes.UPSTREAM_TIMEOUT)
        assertThat(ProblemRegistry.defaultCodeForStatus(599)).isEqualTo(ProblemCodes.INTERNAL)
    }

    // ========== 码表分层与注册 ==========

    @Test
    fun `registered business code participates in status resolution`() {
        val before = ProblemRegistry.statusForCode("capability_disabled")
        assertThat(before).isEqualTo(502) // 未注册兜底
        ProblemRegistry.registerProblem(
            "capability_disabled", 409,
            Bilingual("能力未开通", "capability disabled"),
            Bilingual("该能力未对本企业开通", "this capability is not enabled for your tenant"),
        )
        assertThat(ProblemRegistry.statusForCode("capability_disabled")).isEqualTo(409)
        assertThat(ProblemRegistry.problemTitle("capability_disabled", Lang.ZH))
            .isEqualTo("能力未开通")
        assertThat(ProblemRegistry.problemDetail("capability_disabled", Lang.EN))
            .isEqualTo("this capability is not enabled for your tenant")
    }

    @Test
    fun `registerProblemText merges per language position`() {
        ProblemRegistry.registerProblemText(
            ProblemCodes.CONFLICT, Bilingual("状态冲突（改文案）", ""), Bilingual("", "conflict (en updated)")
        )
        assertThat(ProblemRegistry.problemTitle(ProblemCodes.CONFLICT, Lang.ZH))
            .isEqualTo("状态冲突（改文案）")
        assertThat(ProblemRegistry.problemTitle(ProblemCodes.CONFLICT, Lang.EN)).isEqualTo("conflict")
        assertThat(ProblemRegistry.problemDetail(ProblemCodes.CONFLICT, Lang.ZH))
            .isEqualTo("请求与当前资源状态冲突") // 未动位保持
        assertThat(ProblemRegistry.problemDetail(ProblemCodes.CONFLICT, Lang.EN))
            .isEqualTo("conflict (en updated)")
    }

    @Test
    fun `isSystemCode hits standard table even when overridden`() {
        assertThat(ProblemRegistry.isSystemCode(ProblemCodes.CONFLICT)).isTrue()
        assertThat(ProblemRegistry.isSystemCode(ProblemCodes.UPSTREAM_ERROR)).isTrue()
        ProblemRegistry.registerProblem(
            ProblemCodes.CONFLICT, 412, Bilingual("x", "x"), Bilingual("y", "y")
        )
        assertThat(ProblemRegistry.isSystemCode(ProblemCodes.CONFLICT)).isTrue() // 覆盖不改类别
        assertThat(ProblemRegistry.isSystemCode("capability_disabled")).isFalse() // 业务注册码
        assertThat(ProblemRegistry.isSystemCode("totally_unknown")).isFalse()
    }

    @Test
    fun `typeOf derives kebab uri from snake code`() {
        assertThat(ProblemRegistry.typeOf("unsupported_url")).isEqualTo("/errors/unsupported-url")
        assertThat(ProblemRegistry.typeOf("not_found")).isEqualTo("/errors/not-found")
    }

    // ========== 语言协商 ==========

    @Test
    fun `explicit param wins over header`() {
        assertThat(negotiateLang("en", "zh-CN,zh;q=0.9")).isEqualTo(Lang.EN)
    }

    @Test
    fun `accept-language picks highest q weight`() {
        // q 权重定序（Go 家族同款修正：en;q=0.3,zh;q=0.9 不得误选 en）
        assertThat(negotiateLang(null, "en;q=0.3,zh;q=0.9")).isEqualTo(Lang.ZH)
        assertThat(negotiateLang(null, "zh;q=0.3,en;q=0.9")).isEqualTo(Lang.EN)
        // 同权重保持首现序
        assertThat(negotiateLang(null, "en,zh")).isEqualTo(Lang.EN)
    }

    @Test
    fun `q-zero and invalid entries are skipped`() {
        assertThat(negotiateLang(null, "en;q=0,zh;q=0.9")).isEqualTo(Lang.ZH)
        assertThat(negotiateLang(null, "en;q=abc,zh")).isEqualTo(Lang.ZH)
        assertThat(negotiateLang(null, "fr;q=1.0,zh-CN")).isEqualTo(Lang.ZH)
    }

    @Test
    fun `wildcard and unknown tags fall back to default zh`() {
        assertThat(negotiateLang(null, "*")).isEqualTo(Lang.ZH)
        assertThat(negotiateLang(null, "fr,de;q=0.8")).isEqualTo(Lang.ZH)
        assertThat(negotiateLang(null, null)).isEqualTo(Lang.ZH)
        // 非法参数不顺延失败、落回下一优先级（头可识别则按头）
        assertThat(negotiateLang("ja", "en")).isEqualTo(Lang.EN)
    }

    // ========== 哨兵工厂 ==========

    @Test
    fun `sentinel factories carry standard codes`() {
        assertThat(ProblemException.notFound().code).isEqualTo(ProblemCodes.NOT_FOUND)
        assertThat(ProblemException.conflict("库存不足").detail).isEqualTo("库存不足")
        assertThat(ProblemException.badRequest().message).isEqualTo(ProblemCodes.BAD_REQUEST)
    }

    @Test
    fun `catalog is complete for all twenty two codes in both languages`() {
        val codes = listOf(
            ProblemCodes.BAD_REQUEST, ProblemCodes.UNSUPPORTED_URL, ProblemCodes.UNAUTHORIZED,
            ProblemCodes.FORBIDDEN, ProblemCodes.NOT_FOUND, ProblemCodes.METHOD_NOT_ALLOWED,
            ProblemCodes.CONFLICT, ProblemCodes.LOCKED, ProblemCodes.TOO_MANY_REQUESTS,
            ProblemCodes.NOT_ACCEPTABLE, ProblemCodes.INTERNAL, ProblemCodes.NOT_IMPLEMENTED,
            ProblemCodes.SERVICE_UNAVAILABLE, ProblemCodes.SKELETON_NOT_WIRED, ProblemCodes.PARAM_MISSING,
            ProblemCodes.UPSTREAM_NOT_FOUND, ProblemCodes.UPSTREAM_AUTH_REQUIRED,
            ProblemCodes.UPSTREAM_ANTI_BOT, ProblemCodes.UPSTREAM_RATE_LIMITED,
            ProblemCodes.UPSTREAM_TIMEOUT, ProblemCodes.UPSTREAM_UNAVAILABLE, ProblemCodes.UPSTREAM_ERROR,
        )
        assertThat(codes).hasSize(22)
        codes.forEach { code ->
            assertThat(ProblemRegistry.problemTitle(code, Lang.ZH)).isNotBlank()
            assertThat(ProblemRegistry.problemTitle(code, Lang.EN)).isNotBlank()
            assertThat(ProblemRegistry.problemDetail(code, Lang.ZH)).isNotBlank()
            assertThat(ProblemRegistry.problemDetail(code, Lang.EN)).isNotBlank()
        }
    }
}
