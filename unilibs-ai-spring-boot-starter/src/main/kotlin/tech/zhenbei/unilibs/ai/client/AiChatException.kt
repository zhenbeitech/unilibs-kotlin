package tech.zhenbei.unilibs.ai.client

/**
 * 门面统一异常。`code` 决定消费方的处理姿势：
 * 可重试类（RATE_LIMITED / TIMEOUT / PROVIDER_ERROR）框架内部已按 provider 配置重试过，
 * 抛出即表示重试额度耗尽；不可重试类（CONTENT_FILTER / PARSE_FAILED / CONFIG_ERROR）
 * 首次即抛。消费方依赖 code 分类降级（如客服 brain 的"宁转勿编"以 PARSE_FAILED 为兜底信号）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class AiChatException(
    val code: Code,
    override val message: String,
    val provider: String? = null,
    cause: Throwable? = null,
    private val retryableOverride: Boolean? = null
) : RuntimeException(message, cause) {

    enum class Code {
        /** 限流（429 / TransientAiException 类）——可重试 */
        RATE_LIMITED,

        /** 网络超时/IO——可重试 */
        TIMEOUT,

        /** 供应商侧错误（5xx / 响应畸形等）——可重试 */
        PROVIDER_ERROR,

        /** 内容安全过滤——不可重试 */
        CONTENT_FILTER,

        /** 结构化输出解析失败——不可重试（避免烧 token 重复生成，由消费方决策） */
        PARSE_FAILED,

        /** 结构化输出解析成功但未通过 [AiOutputValidator] 约束（含反馈重试后仍失败）——不可重试（P1，设计 §12.3） */
        INVALID_OUTPUT,

        /** 配置错误（provider 不存在 / 未配置 provider / mock 脚本不可用）——不可重试 */
        CONFIG_ERROR
    }

    /** 是否属于框架可重试类（供测试与消费方判断）；override 用于同类码内区分，如 NonTransient 4xx 归 PROVIDER_ERROR 但不重试 */
    val retryable: Boolean
        get() = retryableOverride ?: (code == Code.RATE_LIMITED || code == Code.TIMEOUT || code == Code.PROVIDER_ERROR)
}
