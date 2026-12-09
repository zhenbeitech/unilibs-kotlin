package tech.zhenbei.unilibs.ai.client

/**
 * 门面调用请求。`operation` 必填——观测/计量/审计的业务维度（如 `kefu-brain-reply`）。
 *
 * <p>`context` 是业务归因键值（如 enterpriseId / userId / conversationId）：框架不解释、
 * 不消费，仅原样透传进 [tech.zhenbei.unilibs.ai.observation.AiCallRecord]，供消费方
 * listener 落审计表/按租户归因 token 成本。勿放敏感明文——它会随记录进入全部监听方。
 *
 * <p>`topP` 是 per-call 核采样（nucleus sampling）覆盖项，null 走 provider 默认值。
 * 注意：`topP` 必须保持在参数列表**末尾**（`context` 之后）——既有 Java 消费方
 * 以 8 个位置参数调用构造器，前插会错位；[JvmOverloads] 生成的
 * 8 参重载与旧主构造 JVM 签名一致，保证源码与二进制兼容。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
data class AiChatRequest @JvmOverloads constructor(
    val messages: List<AiMessage>,
    val operation: String,
    val provider: String?,
    val model: String?,
    val temperature: Double?,
    val maxTokens: Int?,
    val jsonMode: Boolean,
    val context: Map<String, String> = emptyMap(),
    val topP: Double? = null
) {

    init {
        require(messages.isNotEmpty()) { "messages must not be empty" }
        require(operation.isNotBlank()) { "operation must not be blank (observation dimension)" }
    }

    companion object {

        /** chatWithMemory 自动附带的归因键（会话 id）；业务自定义键不受约束 */
        const val CONTEXT_CONVERSATION_ID: String = "conversationId"

        /** 最小请求：仅消息 + operation（provider 走 default，其余走 provider 默认值） */
        @JvmStatic
        fun of(messages: List<AiMessage>, operation: String): AiChatRequest =
            AiChatRequest(messages, operation, null, null, null, null, false)

        /** 单条 user 消息便捷构造 */
        @JvmStatic
        fun of(message: AiMessage, operation: String): AiChatRequest =
            AiChatRequest(listOf(message), operation, null, null, null, null, false)

        /** 最小请求 + 业务归因上下文 */
        @JvmStatic
        fun of(messages: List<AiMessage>, operation: String, context: Map<String, String>): AiChatRequest =
            AiChatRequest(messages, operation, null, null, null, null, false, context)

        /** 全参构造（Java 友好，全必填位置参数） */
        @JvmStatic
        fun of(
            messages: List<AiMessage>,
            operation: String,
            provider: String?,
            model: String?,
            temperature: Double?,
            maxTokens: Int?,
            jsonMode: Boolean
        ): AiChatRequest = AiChatRequest(messages, operation, provider, model, temperature, maxTokens, jsonMode)

        /** 全参构造 + 业务归因上下文 */
        @JvmStatic
        fun of(
            messages: List<AiMessage>,
            operation: String,
            provider: String?,
            model: String?,
            temperature: Double?,
            maxTokens: Int?,
            jsonMode: Boolean,
            context: Map<String, String>
        ): AiChatRequest =
            AiChatRequest(messages, operation, provider, model, temperature, maxTokens, jsonMode, context)

        /** 全参构造 + 业务归因上下文 + topP 采样覆盖（topP 置尾，与构造器参数位一致） */
        @JvmStatic
        fun of(
            messages: List<AiMessage>,
            operation: String,
            provider: String?,
            model: String?,
            temperature: Double?,
            maxTokens: Int?,
            jsonMode: Boolean,
            context: Map<String, String>,
            topP: Double?
        ): AiChatRequest =
            AiChatRequest(messages, operation, provider, model, temperature, maxTokens, jsonMode, context, topP)
    }
}
