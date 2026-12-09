package tech.zhenbei.unilibs.rest.problem

import java.util.concurrent.ConcurrentHashMap

/**
 * 错误文案语言（problem+json title/detail 的本地化维度；zh 为缺省语言）。
 */
enum class Lang(val wire: String) {
    ZH("zh"),
    EN("en"),
    ;

    companion object {
        fun fromWire(wire: String): Lang? = entries.firstOrNull { it.wire == wire }
    }
}

/**
 * 一条双语文案（zh 缺省语言）；按 [pick] 取语言位。
 */
data class Bilingual(val zh: String, val en: String) {
    fun pick(lang: Lang): String = if (lang == Lang.EN) en else zh

    companion object {
        @JvmStatic
        fun of(zh: String, en: String) = Bilingual(zh, en)
    }
}

/**
 * 语言协商：显式参数（如 `?lang=`）> Accept-Language 头 > 缺省 zh（正本
 * §八.10；对齐 unilibs-go/rest problem NegotiateLang）。参数非法（如 fr）
 * 不顺延失败，落回下一优先级；Accept-Language 按权重降序识别——每条
 * `tag;q=x`（q 缺省 1.0、q=0 视为不可接受跳过、q 非法忽略该条），取权重最
 * 高的可识别语言，同权重保持客户端出现序（RFC 9110 §12.5.4）；zh/zh-* →
 * ZH，en/en-* → EN，* → 缺省。入参由出口从传输层取（query 参数值与头原值）。
 */
fun negotiateLang(param: String?, acceptLanguage: String?): Lang {
    parseLangTag(param)?.let { return it }
    if (!acceptLanguage.isNullOrBlank()) {
        var best: Lang? = null
        var bestQ = -1.0f
        for (part in acceptLanguage.split(',')) {
            val (tag, q, ok) = parseWeightedTag(part)
            val lang = if (ok) parseLangTag(tag) else null
            if (lang == null || q <= 0f) continue
            // 严格大于：同权重保持首现序（等价于稳定排序取最优）
            if (q > bestQ) {
                best = lang
                bestQ = q
            }
        }
        best?.let { return it }
    }
    return Lang.ZH
}

/** 拆一条 Accept-Language 项：`tag` 或 `tag;q=权重`；权重非数值/负数 → 该条作废。 */
private fun parseWeightedTag(part: String): Triple<String, Float, Boolean> {
    val trimmed = part.trim()
    val i = trimmed.indexOf(';')
    if (i < 0) return Triple(trimmed, 1f, trimmed.isNotEmpty())
    val tag = trimmed.substring(0, i).trim()
    val attr = trimmed.substring(i + 1).trim()
    if (attr.length < 2 || (attr[0] != 'q' && attr[0] != 'Q') || attr[1] != '=') {
        return Triple("", 0f, false)
    }
    val weight = attr.substring(2).trim().toFloatOrNull() ?: return Triple("", 0f, false)
    if (weight < 0f) return Triple("", 0f, false)
    return Triple(tag, weight, tag.isNotEmpty())
}

/** 单条语言标签解析（剥 ;q= 权重段后前缀匹配）；不认识返回 null。 */
private fun parseLangTag(tag: String?): Lang? {
    if (tag == null) return null
    val t = tag.substringBefore(';').trim().lowercase()
    return when {
        t == "zh" || t.startsWith("zh-") || t == "*" -> Lang.ZH
        t == "en" || t.startsWith("en-") -> Lang.EN
        else -> null
    }
}

/**
 * problem+json 码表注册处（对齐 unilibs-go/rest problem 的目录/注册/状态网关
 * 三件）：标准码表只收与资源无关的通用码（[ProblemCodes] 全集，双语文案目录
 * 内置）；业务语义的码由各服务装配期经 [registerProblem] 注册——库是抽象，
 * 业务码归消费方。全部纯函数零框架依赖，HTTP 绑定由 web 包统一出口持有。
 */
object ProblemRegistry {

    /** 消费方注册的业务码状态映射（[registerProblem] 写入，[statusForCode] 优先读取）。 */
    private val registeredStatuses = ConcurrentHashMap<String, Int>()

    /** 标准码表的双语文案目录（title 按 RFC 9457 语义「按类型稳定」）。 */
    private val titles = ConcurrentHashMap(defaultProblemTitles())

    /** 标准码表的用户可行动提示目录（通用措辞，不含业务域词汇）。 */
    private val details = ConcurrentHashMap(defaultProblemDetails())

    /** 系统码全集快照：以标准码表收录为准（15 值），初始化期定格——后续注册
     *  对文案目录的写入不影响判定。「收录进标准码表」即声明系统码，单一事实源。 */
    private val systemCodes: Set<String> = HashSet(defaultProblemTitles().keys)

    /**
     * 状态网关映射：先查消费方注册表，再落标准码表。客户端问题 400（语法/
     * 缺参）、401（未认证）、404（目标不存在）、406（表示不可接受）与 422
     * （语法合法但业务不支持）；上游问题按故障性质细分 502（业务性失败：
     * 无目标/需认证/风控/兜底）/503（不可达 + 限流——上游 429 不透传）/504
     * （超时）。**下游 4xx 一律不透传**（防把调用方前端误踢登录页），原始
     * 状态走 UpstreamInfo.httpStatus。未注册的未知码兜底 502（网关原则：
     * 不可判别按上游失败处理——只注文案未注状态属装配缺陷，测试期应暴露）。
     */
    @JvmStatic
    fun statusForCode(code: String): Int {
        registeredStatuses[code]?.let { return it }
        return when (code) {
            ProblemCodes.BAD_REQUEST, ProblemCodes.PARAM_MISSING -> 400
            ProblemCodes.UNSUPPORTED_URL -> 422
            ProblemCodes.UNAUTHORIZED -> 401
            ProblemCodes.FORBIDDEN -> 403
            ProblemCodes.NOT_FOUND -> 404
            ProblemCodes.METHOD_NOT_ALLOWED -> 405
            ProblemCodes.PAYLOAD_TOO_LARGE -> 413
            ProblemCodes.CONFLICT -> 409
            ProblemCodes.LOCKED -> 423
            ProblemCodes.TOO_MANY_REQUESTS -> 429
            ProblemCodes.NOT_ACCEPTABLE -> 406
            ProblemCodes.INTERNAL -> 500
            ProblemCodes.NOT_IMPLEMENTED, ProblemCodes.SKELETON_NOT_WIRED -> 501
            ProblemCodes.SERVICE_UNAVAILABLE -> 503
            ProblemCodes.UPSTREAM_TIMEOUT -> 504
            ProblemCodes.UPSTREAM_UNAVAILABLE, ProblemCodes.UPSTREAM_RATE_LIMITED -> 503
            // upstream_not_found / auth / anti_bot / error 与未注册码
            else -> 502
        }
    }

    /**
     * 未显式分类的错误按 HTTP 状态落缺省业务码（薄壳出口的存量调用点走这
     * 里；与 [statusForCode] 按状态桶互逆——一桶多码取代表码，如 503 桶 =
     * unavailable/rate_limited 两码，取 upstream_unavailable）。未知状态兜底
     * internal。
     */
    @JvmStatic
    fun defaultCodeForStatus(status: Int): String = when (status) {
        400 -> ProblemCodes.BAD_REQUEST
        401 -> ProblemCodes.UNAUTHORIZED
        403 -> ProblemCodes.FORBIDDEN
        404 -> ProblemCodes.NOT_FOUND
        405 -> ProblemCodes.METHOD_NOT_ALLOWED
        413 -> ProblemCodes.PAYLOAD_TOO_LARGE
        406 -> ProblemCodes.NOT_ACCEPTABLE
        409 -> ProblemCodes.CONFLICT
        422 -> ProblemCodes.UNSUPPORTED_URL
        423 -> ProblemCodes.LOCKED
        429 -> ProblemCodes.TOO_MANY_REQUESTS
        501 -> ProblemCodes.SKELETON_NOT_WIRED
        502 -> ProblemCodes.UPSTREAM_ERROR
        503 -> ProblemCodes.UPSTREAM_UNAVAILABLE
        504 -> ProblemCodes.UPSTREAM_TIMEOUT
        else -> ProblemCodes.INTERNAL
    }

    /**
     * 业务码 → 问题类型 URI（snake → kebab：unsupported_url →
     * `/errors/unsupported-url`）。相对 URI RFC 9457 合法（无部署域名概念）。
     */
    @JvmStatic
    fun typeOf(code: String): String = "/errors/" + code.replace('_', '-')

    /**
     * 判别系统码（正本 §八.10 两级错误模型）：标准码表命中即系统级——即使
     * 业务经 [registerProblem] 覆盖了该码的状态/文案，类别仍是系统码；业务
     * 注册码与未知码恒 false。典型用法：出口日志/告警分流——系统 5xx 告警
     * 值班，业务 4xx 进指标。
     */
    @JvmStatic
    fun isSystemCode(code: String): Boolean = code in systemCodes

    /**
     * 注册一个业务错误码：状态映射 + 双语文案（服务装配期调用）。标准码表
     * 只收通用码；「某数据源未接入」这类业务语义的码由各服务在此定义。语言
     * 位留空则该位不覆盖（对已收录码可只改一语，对全新码应两语齐给）。已注
     * 册码优先于标准码表参与 [statusForCode] 判定。
     */
    @JvmStatic
    fun registerProblem(code: String, status: Int, title: Bilingual?, detail: Bilingual?) {
        registeredStatuses[code] = status
        registerProblemText(code, title, detail)
    }

    /**
     * 整码覆盖一个业务码的双语文案（服务装配期调用）；按语言位合并——留空
     * 的语言位保持目录原值，便于只改一语。不注册状态映射；全新业务码应走
     * [registerProblem]。
     */
    @JvmStatic
    fun registerProblemText(code: String, title: Bilingual?, detail: Bilingual?) {
        title?.takeIf { it.zh.isNotBlank() || it.en.isNotBlank() }?.let { new ->
            titles.merge(code, new) { old, _ ->
                Bilingual(new.zh.ifBlank { old.zh }, new.en.ifBlank { old.en })
            }
        }
        detail?.takeIf { it.zh.isNotBlank() || it.en.isNotBlank() }?.let { new ->
            details.merge(code, new) { old, _ ->
                Bilingual(new.zh.ifBlank { old.zh }, new.en.ifBlank { old.en })
            }
        }
    }

    /** 业务码在指定语言下的稳定短标题；未收录返回 null（出口兜底，如回退 code 字面量）。 */
    @JvmStatic
    fun problemTitle(code: String, lang: Lang): String? = titles[code]?.pick(lang)

    /** 业务码在指定语言下的用户可行动提示；未收录返回 null（出口兜底回原始技术文案，永不空 detail）。 */
    @JvmStatic
    fun problemDetail(code: String, lang: Lang): String? = details[code]?.pick(lang)

    /** 测试期复位：清注册表、目录回缺省（Go resetProblemRegistry 同款；生产勿调）。 */
    internal fun resetForTests() {
        registeredStatuses.clear()
        titles.clear()
        titles.putAll(defaultProblemTitles())
        details.clear()
        details.putAll(defaultProblemDetails())
    }
}

/** 标准码表缺省双语文案目录（23 值，与 unilibs-go/rest problem 逐条对齐）。 */
private fun defaultProblemTitles(): Map<String, Bilingual> = mapOf(
    ProblemCodes.BAD_REQUEST to Bilingual("参数错误", "bad request"),
    ProblemCodes.UNSUPPORTED_URL to Bilingual("不支持的链接", "unsupported url"),
    ProblemCodes.UNAUTHORIZED to Bilingual("未授权", "unauthorized"),
    ProblemCodes.FORBIDDEN to Bilingual("无权限", "forbidden"),
    ProblemCodes.NOT_FOUND to Bilingual("目标不存在", "not found"),
    ProblemCodes.METHOD_NOT_ALLOWED to Bilingual("方法不支持", "method not allowed"),
    ProblemCodes.PAYLOAD_TOO_LARGE to Bilingual("请求体过大", "payload too large"),
    ProblemCodes.CONFLICT to Bilingual("状态冲突", "conflict"),
    ProblemCodes.LOCKED to Bilingual("并发冲突", "locked"),
    ProblemCodes.TOO_MANY_REQUESTS to Bilingual("请求过于频繁", "too many requests"),
    ProblemCodes.NOT_ACCEPTABLE to Bilingual("表示不可接受", "not acceptable"),
    ProblemCodes.INTERNAL to Bilingual("服务内部错误", "internal error"),
    ProblemCodes.NOT_IMPLEMENTED to Bilingual("功能未实现", "not implemented"),
    ProblemCodes.SERVICE_UNAVAILABLE to Bilingual("服务暂不可用", "service unavailable"),
    ProblemCodes.SKELETON_NOT_WIRED to Bilingual("能力未实现", "not implemented"),
    ProblemCodes.PARAM_MISSING to Bilingual("缺少参数", "param missing"),
    ProblemCodes.UPSTREAM_NOT_FOUND to Bilingual("上游无此目标", "upstream not found"),
    ProblemCodes.UPSTREAM_AUTH_REQUIRED to Bilingual("上游需认证", "upstream auth required"),
    ProblemCodes.UPSTREAM_ANTI_BOT to Bilingual("上游风控拦截", "upstream anti-bot"),
    ProblemCodes.UPSTREAM_RATE_LIMITED to Bilingual("上游限流", "upstream rate limited"),
    ProblemCodes.UPSTREAM_TIMEOUT to Bilingual("上游超时", "upstream timeout"),
    ProblemCodes.UPSTREAM_UNAVAILABLE to Bilingual("上游不可用", "upstream unavailable"),
    ProblemCodes.UPSTREAM_ERROR to Bilingual("上游失败", "upstream error"),
)

private fun defaultProblemDetails(): Map<String, Bilingual> = mapOf(
    ProblemCodes.BAD_REQUEST to Bilingual(
        "请求参数不合法，请检查入参",
        "invalid request parameters, please check your input",
    ),
    ProblemCodes.UNSUPPORTED_URL to Bilingual(
        "暂不支持该链接",
        "this link is not supported",
    ),
    ProblemCodes.UNAUTHORIZED to Bilingual(
        "缺少或无效的凭证",
        "missing or invalid credentials",
    ),
    ProblemCodes.FORBIDDEN to Bilingual(
        "已登录但无该操作权限",
        "you are not allowed to perform this operation",
    ),
    ProblemCodes.NOT_FOUND to Bilingual(
        "请求的目标不存在或已失效",
        "the requested target does not exist or is no longer available",
    ),
    ProblemCodes.METHOD_NOT_ALLOWED to Bilingual(
        "该 HTTP 方法不适用于此端点",
        "the HTTP method is not supported by this endpoint",
    ),
    ProblemCodes.PAYLOAD_TOO_LARGE to Bilingual(
        "请求体超出大小上限",
        "the request body exceeds the allowed size limit",
    ),
    ProblemCodes.CONFLICT to Bilingual(
        "请求与当前资源状态冲突",
        "the request conflicts with the current state of the resource",
    ),
    ProblemCodes.LOCKED to Bilingual(
        "并发请求冲突，请稍后重试",
        "a concurrent request is in flight, please retry later",
    ),
    ProblemCodes.TOO_MANY_REQUESTS to Bilingual(
        "请求过于频繁，请稍后重试",
        "too many requests, please slow down and retry later",
    ),
    ProblemCodes.NOT_ACCEPTABLE to Bilingual(
        "无可接受的响应表示",
        "no acceptable representation",
    ),
    ProblemCodes.INTERNAL to Bilingual(
        "服务内部错误，请稍后重试",
        "internal server error, please try again later",
    ),
    ProblemCodes.NOT_IMPLEMENTED to Bilingual(
        "该功能尚未实现或未开启",
        "this capability is not implemented or not enabled",
    ),
    ProblemCodes.SERVICE_UNAVAILABLE to Bilingual(
        "服务暂不可用，请稍后重试",
        "the service is temporarily unavailable, please try again later",
    ),
    ProblemCodes.SKELETON_NOT_WIRED to Bilingual(
        "该能力尚未实现",
        "this capability is not implemented yet",
    ),
    ProblemCodes.PARAM_MISSING to Bilingual(
        "缺少必填参数或参数格式不正确",
        "required parameter missing or invalid",
    ),
    ProblemCodes.UPSTREAM_NOT_FOUND to Bilingual(
        "上游目标不存在或已失效，请更换后重试",
        "the upstream target does not exist or is no longer available, please try another one",
    ),
    ProblemCodes.UPSTREAM_AUTH_REQUIRED to Bilingual(
        "暂时无法读取上游内容，上游页面可能需要登录或无权限",
        "cannot read from upstream, the page may require login or access permission",
    ),
    ProblemCodes.UPSTREAM_ANTI_BOT to Bilingual(
        "被上游风控拦截，请稍后重试",
        "blocked by upstream anti-bot measures, please try again later",
    ),
    ProblemCodes.UPSTREAM_RATE_LIMITED to Bilingual(
        "上游服务限流中，请稍后重试",
        "the upstream service is rate limiting, please try again later",
    ),
    ProblemCodes.UPSTREAM_TIMEOUT to Bilingual(
        "上游响应超时，请稍后重试",
        "the upstream response timed out, please try again later",
    ),
    ProblemCodes.UPSTREAM_UNAVAILABLE to Bilingual(
        "上游服务暂不可达，请稍后重试",
        "the upstream service is temporarily unreachable, please try again later",
    ),
    ProblemCodes.UPSTREAM_ERROR to Bilingual(
        "上游请求失败，请重试",
        "the upstream request failed, please retry",
    ),
)
