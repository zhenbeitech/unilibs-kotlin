package tech.zhenbei.unilibs.ai.embedding

/**
 * Embedding 门面（P2，设计 §5.2；概念地图知识层积木）。与 [tech.zhenbei.unilibs.ai.client.AiChatClient]
 * 同一套约定：operation 必填（观测/路由维度）、provider 可空（operation 路由 → default-provider）、
 * per-provider 限流复用、AiCallRecord 发布（completionTokens=0）。
 *
 * <p>向量库写入侧（DocumentService/SimpleVectorStore）消费的是框架内部暴露的 Spring AI
 * `EmbeddingModel` Bean；本门面面向业务侧直接取向量（如长期记忆的语义检索入口）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
interface AiEmbeddingClient {

    /** 单文本嵌入 */
    fun embed(text: String, operation: String): FloatArray

    /** 批量嵌入（默认 provider / operation 路由） */
    fun embedAll(texts: List<String>, operation: String): List<FloatArray>

    /** 批量嵌入，显式 provider 优先于 operation 路由 */
    fun embedAll(texts: List<String>, operation: String, provider: String?): List<FloatArray>

    /**
     * 批量嵌入全参入口：显式 provider + 业务归因上下文（原样透传进 AiCallRecord，
     * 同 [tech.zhenbei.unilibs.ai.client.AiChatRequest.context] 约定）。
     */
    fun embedAll(
        texts: List<String>,
        operation: String,
        provider: String?,
        context: Map<String, String>
    ): List<FloatArray>
}
