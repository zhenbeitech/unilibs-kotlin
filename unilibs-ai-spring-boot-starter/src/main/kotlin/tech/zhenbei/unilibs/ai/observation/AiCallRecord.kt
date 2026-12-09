package tech.zhenbei.unilibs.ai.observation

/**
 * 一次门面调用的完整记录（成功与失败路径都发布；重试聚合成一条，attempts 承载次数）。
 *
 * <p>消费方实现 [AiCallListener] 落自己的审计表，框架不落库、不感知表结构。`stream` 入口不发布（流式用量
 * 在 P1 无法可靠采集）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
data class AiCallRecord(
    /** 请求 operation（观测主维度，消费方约定为有限集合——同时是 Micrometer tag） */
    val operation: String,

    /** 实际生效 provider（路由后，非请求原始值） */
    val provider: String,

    /** 实际生效模型 */
    val model: String,

    /** true=成功返回；false=抛出 AiChatException */
    val success: Boolean,

    /** AiChatException.code.name；成功为 null */
    val errorCode: String?,

    /** 用量（失败路径为 0） */
    val promptTokens: Int,

    /** 用量（失败路径为 0） */
    val completionTokens: Int,

    /** 总耗时（含全部重试尝试） */
    val latencyMs: Long,

    /** 实际尝试次数（含首次；>1 即发生过重试） */
    val attempts: Int,

    /** 首条消息摘要：前 64 字符 + 总字符数；prompt 全文永不进记录 */
    val promptDigest: String,

    /** 事件时间（epoch millis） */
    val timestamp: Long,

    /**
     * 业务归因上下文（§14）：请求侧注入的原样透传（enterpriseId/userId/conversationId…），
     * 框架不解释。Micrometer 桥不将其作为 tag（高基数）；审计/成本归因由消费方 listener 消费。
     */
    val context: Map<String, String> = emptyMap()
) {

    companion object {

        /** 摘要规则：前 64 字符 + 总长（observation 之外不复制 prompt 全文） */
        @JvmStatic
        fun digestOf(text: String): String {
            val head = if (text.length <= DIGEST_LENGTH) text else text.substring(0, DIGEST_LENGTH)
            return "$head…(len=${text.length})"
        }

        private const val DIGEST_LENGTH = 64
    }
}
