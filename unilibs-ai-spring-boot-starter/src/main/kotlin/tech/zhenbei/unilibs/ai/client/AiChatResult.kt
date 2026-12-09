package tech.zhenbei.unilibs.ai.client

/**
 * 门面调用结果：正文 + 实际模型 + 用量 + 延迟。不含任何 Spring AI 类型。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
data class AiChatResult(
    val content: String,
    val model: String,
    val provider: String,
    val usage: AiUsage,
    val latencyMs: Long
)

/**
 * token 用量。部分端点不回 usage 时为 0（不作为错误）。
 */
data class AiUsage(val promptTokens: Int, val completionTokens: Int) {

    val totalTokens: Int
        get() = promptTokens + completionTokens

    companion object {
        private val ZERO = AiUsage(0, 0)

        @JvmStatic
        fun zero(): AiUsage = ZERO
    }
}
