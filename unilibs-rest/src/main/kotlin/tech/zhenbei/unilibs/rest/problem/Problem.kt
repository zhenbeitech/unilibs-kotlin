package tech.zhenbei.unilibs.rest.problem

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.Instant

/**
 * RFC 9457 problem+json 错误信封（R6 单一错误契约，正本 §八.2/§八.10；对齐
 * unilibs-go/rest problem 子包 Problem）：前五成员是 RFC 9457 标准位，其余是
 * 本契约的扩展位。
 *
 * - `code`（string）是业务分类、程序判断唯一依据，与 `status`（管传输）两维
 *   分离——禁止解析 title/detail 文案；
 * - `title`/`detail` 随语言协商本地化（显式参数 > Accept-Language 头 > 缺省
 *   zh，见 [negotiateLang]）；`debug` 收不翻译的原始技术文案（排障对账用）；
 * - `instance` 约定 `路径#trace_id`；`trace_id` 与访问日志同 id，响应另带
 *   `X-Trace-Id` 头；`timestamp` 错误发生时刻（ISO 8601 UTC）；
 * - `upstream`/`errors` 按错误来源可选出现：下游外部服务上下文（聚合域，
 *   下游 4xx 一律不透传——原始状态走 [UpstreamInfo.httpStatus]）与字段级
 *   校验明细（JSON Pointer，RFC 6901）。
 *
 * 错误表示不参与内容协商（RFC 9110 §12.5.1）：错误响应恒
 * `application/problem+json`，Accept 头不约束错误表示。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class Problem(
    /** 问题类型 URI（`/errors/<slug>`，由 code 派生，见 [typeOf]）。 */
    @JsonProperty("type") val type: String,
    /** 按类型稳定的短标题（随语言协商本地化）。 */
    @JsonProperty("title") val title: String,
    /** HTTP 状态（= 响应状态码）。 */
    @JsonProperty("status") val status: Int,
    /** 用户可行动提示（随语言协商本地化）。 */
    @JsonProperty("detail") val detail: String,
    /** 本次错误出现实例（约定 `路径#trace_id`；trace 缺席时整体缺席）。 */
    @JsonProperty("instance") val instance: String? = null,
    /** 业务错误码，程序判断唯一依据。恒有值（错误响应必带）。 */
    @JsonProperty("code") val code: String,
    /** 错误发生时刻（ISO 8601 UTC）。恒有值。 */
    @JsonProperty("timestamp") val timestamp: Instant,
    /** 与访问日志同 id，可对账。 */
    @JsonProperty("trace_id") val traceId: String? = null,
    /** 下游外部服务错误上下文（聚合/转发域专属）。 */
    @JsonProperty("upstream") val upstream: UpstreamInfo? = null,
    /** 字段级校验明细（JSON Pointer，RFC 6901）。 */
    @JsonProperty("errors") val errors: List<FieldError>? = null,
    /** 原始技术文案（不翻译）。恒有值（可为空串——与 Go 零值形态一致）。 */
    @JsonProperty("debug") val debug: String = "",
)

/**
 * 下游外部服务错误上下文（problem+json 扩展成员 `upstream`）：[provider] 是
 * 失败目标标识（如 `partner:detail`，多目标全败时逗号并列），[httpStatus] 是
 * 第三方原始 HTTP 状态（null = 非上游响应，字段缺席）。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class UpstreamInfo(
    @JsonProperty("provider") val provider: String? = null,
    @JsonProperty("http_status") val httpStatus: Int? = null,
)

/**
 * 字段级校验错误（`errors[]` 成员）：[pointer] 为 JSON Pointer（RFC 6901）
 * 字段路径；[code] 是机器关键词（required 等，词表由消费方自定并写进自身
 * API 文档）；[message] 是约束提示——机器口径，不做逐字段双语（本地化汇总
 * 在 detail）。
 *
 * `errors[]` 是批量语义：校验层全量收集后一次返回（表单多项同错一揽子回显），
 * 不 fail-fast；前端按 pointer 精确回填到表单项。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class FieldError(
    @JsonProperty("pointer") val pointer: String,
    @JsonProperty("code") val code: String,
    @JsonProperty("message") val message: String,
)
