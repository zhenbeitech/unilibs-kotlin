package tech.zhenbei.unilibs.ai.service

import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.Message
import org.springframework.ai.chat.messages.MessageType
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.ai.document.Document

import reactor.core.publisher.Flux

import tech.zhenbei.unilibs.ai.client.AiChatClient
import tech.zhenbei.unilibs.ai.client.AiChatException
import tech.zhenbei.unilibs.ai.client.AiChatRequest
import tech.zhenbei.unilibs.ai.client.AiMessage
import tech.zhenbei.unilibs.ai.context.AiHistoryTrimmer

/**
 * 门面之上的便利层（P2 扩展，设计 §5.4/§5.5）：chat/stream/structure 直通；
 * chatWithMemory 挂 ChatMemory 窗口；ragChat 走门面级检索增强。
 *
 * <p>均为便捷入口——消费方自管历史/自管检索（CRM v1 形态）时直接用 [AiChatClient] 即可，
 * 本类不承载业务语义。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class ChatService(
    private val aiChatClient: AiChatClient,
    private val chatMemory: ChatMemory? = null,
    private val documentService: DocumentService? = null
) {

    /** 简单聊天（operation 默认 "chat"，建议显式传入业务操作名以获得观测维度） */
    @JvmOverloads
    fun chat(message: String, operation: String = "chat"): String =
        aiChatClient.chat(AiChatRequest.of(listOf(AiMessage.user(message)), operation)).content

    /** 流式聊天 */
    @JvmOverloads
    fun streamChat(message: String, operation: String = "chat"): Flux<String> =
        aiChatClient.stream(AiChatRequest.of(listOf(AiMessage.user(message)), operation))

    /** 结构化输出 */
    @JvmOverloads
    fun <T : Any> chatWithStructure(message: String, targetClass: Class<T>, operation: String = "structure"): T =
        aiChatClient.chatStructured(AiChatRequest.of(listOf(AiMessage.user(message)), operation), targetClass)

    /**
     * 带会话记忆的聊天（§5.4）：读窗口 → 追加本轮 → 调门面 → 写回 user+assistant。
     * tokenBudget 提供时按预算裁剪（AiHistoryTrimmer），否则仅受 ChatMemory 窗口条数约束。
     *
     * @throws AiChatException CONFIG_ERROR——memory.enabled 未开启
     */
    @JvmOverloads
    fun chatWithMemory(
        conversationId: String,
        message: String,
        operation: String = "chat-memory",
        tokenBudget: Int? = null
    ): String {
        val memory = chatMemory
            ?: throw AiChatException(
                AiChatException.Code.CONFIG_ERROR,
                "chat memory not enabled (set unilibs.ai.memory.enabled=true or provide a ChatMemory bean)"
            )
        val history = memory.get(conversationId).mapNotNull(::toAiMessage)
        val all = history + AiMessage.user(message)
        val messages = tokenBudget
            ?.let { AiHistoryTrimmer.trim(all, maxMessages = Int.MAX_VALUE, tokenBudget = it) }
            ?: all
        // 会话 id 自动进归因上下文（§14）——带记忆调用必有会话，审计/成本按会话归因零额外动作
        val request = AiChatRequest.of(
            messages, operation,
            mapOf(AiChatRequest.CONTEXT_CONVERSATION_ID to conversationId)
        )
        val reply = aiChatClient.chat(request).content
        memory.add(conversationId, listOf(UserMessage(message), AssistantMessage(reply)))
        return reply
    }

    /**
     * 检索增强聊天（§5.5，门面级 RAG）：检索 topK 片段注入用户消息后生成。
     *
     * @throws AiChatException CONFIG_ERROR——未配置向量库（不静默假 RAG）
     */
    @JvmOverloads
    fun ragChat(message: String, operation: String = "rag-chat", topK: Int = 4): String {
        val service = documentService
            ?: throw AiChatException(
                AiChatException.Code.CONFIG_ERROR,
                "no vector store configured (set unilibs.ai.vectorstore.enabled=true or provide a VectorStore bean)"
            )
        if (!service.hasVectorStore) {
            throw AiChatException(
                AiChatException.Code.CONFIG_ERROR,
                "no vector store configured (set unilibs.ai.vectorstore.enabled=true or provide a VectorStore bean)"
            )
        }
        val documents = service.searchSimilarDocuments(message, topK)
        val prompt = if (documents.isEmpty()) message else ragPrompt(message, documents)
        return aiChatClient.chat(AiChatRequest.of(listOf(AiMessage.user(prompt)), operation)).content
    }

    // ---------- 内部 ----------

    private fun ragPrompt(message: String, documents: List<Document>): String {
        val context = documents.joinToString("\n---\n") { it.text ?: "" }
        return "请仅依据以下知识片段回答问题；知识片段没有答案就直说不知道，不要编造。\n\n" +
                "<知识片段>\n$context\n</知识片段>\n\n问题：$message"
    }

    /** Spring AI Message → 门面 AiMessage（TOOL 消息与空内容跳过） */
    private fun toAiMessage(message: Message): AiMessage? {
        val text = message.text.orEmpty()
        if (text.isBlank()) return null
        return when (message.messageType) {
            MessageType.SYSTEM -> AiMessage.system(text)
            MessageType.USER -> AiMessage.user(text)
            MessageType.ASSISTANT -> AiMessage.assistant(text)
            else -> null
        }
    }
}
