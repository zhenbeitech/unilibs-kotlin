package tech.zhenbei.unilibs.rest.problem

/**
 * 标准 string 码表（R6 单一错误契约，正本 §八.10；对齐 unilibs-go/rest problem
 * 子包 ProblemCode）：全部 HTTP 面（管理域 + 聚合域）错误响应恒 problem+json，
 * `code`（string，snake_case）是业务分类、程序判断唯一依据，与 HTTP `status`
 * （管传输）两维分离。
 *
 * 码表分层（库只出抽象）：本对象只收与资源无关的通用码（客户端 12 + 服务侧 4
 * + 上游故障族 7 = 23 值）；业务语义的码（如「某数据源未接入」）不入库，由各
 * 服务装配期经 [ProblemRegistry.registerProblem] 注册（状态映射 + 双语文案）
 * ——code 是开放 string，本对象只是标准码表常量，不封值域。
 *
 * 两级错误模型（正本 §八.10）：系统错误词表与资源无关，全集即下方标准码表
 * 15 值（[ProblemRegistry.isSystemCode] 判别——标准表命中即系统，即使被注册
 * 覆盖状态/文案）；业务错误由各服务自行注册。系统码演进规则：业务需要新
 * 系统码提级进 unilibs 协议件，不在本地注册——本地注册的「系统码」他服不识，
 * 即业务码。
 *
 * 典型用法：edge 日志/告警分流——系统 5xx 告警值班，业务 4xx 进指标。
 */
object ProblemCodes {

    // ========== 客户端侧（4xx） ==========

    /** 请求参数不合法（语法/格式错）。 */
    const val BAD_REQUEST = "bad_request"

    /** 缺少必填参数或参数格式不正确。 */
    const val PARAM_MISSING = "param_missing"

    /** 缺少或无效的凭证（未认证，401）。 */
    const val UNAUTHORIZED = "unauthorized"

    /** 已登录但无该操作权限（403）。 */
    const val FORBIDDEN = "forbidden"

    /** 请求的目标不存在或已失效（404）。 */
    const val NOT_FOUND = "not_found"

    /** 该 HTTP 方法不适用于此端点（405）。 */
    const val METHOD_NOT_ALLOWED = "method_not_allowed"

    /** 请求体超出上限（multipart 超限等，413）。 */
    const val PAYLOAD_TOO_LARGE = "payload_too_large"

    /** 请求与当前资源状态冲突（409）。 */
    const val CONFLICT = "conflict"

    /** 并发请求冲突（423）。 */
    const val LOCKED = "locked"

    /** 请求过于频繁（429）。 */
    const val TOO_MANY_REQUESTS = "too_many_requests"

    /** 无可接受的响应表示（内容协商失败，406）。 */
    const val NOT_ACCEPTABLE = "not_acceptable"

    /** 语法合法但业务不支持（422）。 */
    const val UNSUPPORTED_URL = "unsupported_url"

    // ========== 服务侧（5xx） ==========

    /** 平台内部错误（500）。 */
    const val INTERNAL = "internal"

    /** 该功能尚未实现或未开启（501）。 */
    const val NOT_IMPLEMENTED = "not_implemented"

    /** 能力未实现（骨架未接线，501）。 */
    const val SKELETON_NOT_WIRED = "skeleton_not_wired"

    /** 服务暂不可用（503）。 */
    const val SERVICE_UNAVAILABLE = "service_unavailable"

    // ========== 上游故障族（聚合/转发域；状态网关细分见 ProblemRegistry.statusForCode） ==========

    /** 上游目标不存在或已失效（502）。 */
    const val UPSTREAM_NOT_FOUND = "upstream_not_found"

    /** 上游需认证（502）。 */
    const val UPSTREAM_AUTH_REQUIRED = "upstream_auth_required"

    /** 被上游风控拦截（502）。 */
    const val UPSTREAM_ANTI_BOT = "upstream_anti_bot"

    /** 上游限流（503——上游 429 不透传）。 */
    const val UPSTREAM_RATE_LIMITED = "upstream_rate_limited"

    /** 上游响应超时（504）。 */
    const val UPSTREAM_TIMEOUT = "upstream_timeout"

    /** 上游不可达（503）。 */
    const val UPSTREAM_UNAVAILABLE = "upstream_unavailable"

    /** 上游请求失败（兜底，502）。 */
    const val UPSTREAM_ERROR = "upstream_error"
}
