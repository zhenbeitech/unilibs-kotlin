package tech.zhenbei.unilibs.ai.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.vectorstore.SimpleVectorStore
import reactor.core.publisher.Flux
import tech.zhenbei.unilibs.ai.client.*
import tech.zhenbei.unilibs.ai.embedding.MockEmbeddingModel

class ChatServiceTest {

    /** 记录请求并返回固定内容的门面替身 */
    private class RecordingClient(content: String) : AiChatClient {
        val requests = mutableListOf<AiChatRequest>()
        private val result = AiChatResult(content, "fake-model", "fake", AiUsage(1, 1), 1)

        override fun chat(request: AiChatRequest): AiChatResult {
            requests += request
            return result
        }

        override fun stream(request: AiChatRequest): Flux<String> {
            requests += request
            return Flux.just(result.content)
        }

        override fun <T : Any> chatStructured(request: AiChatRequest, targetClass: Class<T>): T {
            requests += request
            return targetClass.getDeclaredConstructor().newInstance()
        }

        override fun <T : Any> chatStructured(
            request: AiChatRequest,
            targetClass: Class<T>,
            validator: tech.zhenbei.unilibs.ai.client.AiOutputValidator<T>
        ): T = chatStructured(request, targetClass)
    }

    @Test
    fun `chat delegates with default operation`() {
        val client = RecordingClient("回复内容")
        val service = ChatService(client)

        assertEquals("回复内容", service.chat("你好"))
        assertEquals("chat", client.requests.single().operation)
        assertEquals(AiMessage.ROLE_USER, client.requests.single().messages.single().role)
    }

    @Test
    fun `chat forwards custom operation`() {
        val client = RecordingClient("x")
        val service = ChatService(client)

        service.chat("你好", operation = "kefu-brain-reply")

        assertEquals("kefu-brain-reply", client.requests.single().operation)
    }

    @Test
    fun `stream delegates`() {
        val client = RecordingClient("流式内容")
        val service = ChatService(client)

        val collected = service.streamChat("你好", operation = "op").collectList().block()!!

        assertEquals(listOf("流式内容"), collected)
        assertEquals("op", client.requests.single().operation)
    }

    @Test
    fun `chatWithStructure delegates with default operation`() {
        val client = RecordingClient("{}")
        val service = ChatService(client)

        val parsed = service.chatWithStructure("hi", SampleTarget::class.java)

        assertEquals(SampleTarget(), parsed)
        assertEquals("structure", client.requests.single().operation)
    }

    class SampleTarget {
        override fun equals(other: Any?) = other is SampleTarget
        override fun hashCode() = 1
    }

    // ---------- P2：chatWithMemory（§5.4） ----------

    @Test
    fun `chatWithMemory carries conversation across turns`() {
        val client = RecordingClient("回复：好的")
        val memory: ChatMemory = MessageWindowChatMemory.builder()
            .chatMemoryRepository(InMemoryChatMemoryRepository())
            .maxMessages(20)
            .build()
        val service = ChatService(client, chatMemory = memory)

        service.chatWithMemory("conv-1", "第一句", operation = "mem-test")
        service.chatWithMemory("conv-1", "第二句", operation = "mem-test")

        // 第二轮请求应包含第一轮的 user + assistant
        val secondRequest = client.requests[1]
        val roles = secondRequest.messages.map { it.role }
        assertEquals(listOf("user", "assistant", "user"), roles)
        assertEquals("第一句", secondRequest.messages[0].content)
        assertEquals("回复：好的", secondRequest.messages[1].content)
        assertEquals("第二句", secondRequest.messages[2].content)
        // 会话隔离：另一会话不受影响
        service.chatWithMemory("conv-2", "另一会话", operation = "mem-test")
        val third = client.requests[2]
        assertTrue(third.messages.none { it.content == "第一句" })
        // 归因：每轮请求自动携带 conversationId 上下文（§14）
        assertEquals("conv-1", client.requests[0].context[AiChatRequest.CONTEXT_CONVERSATION_ID])
        assertEquals("conv-1", client.requests[1].context[AiChatRequest.CONTEXT_CONVERSATION_ID])
        assertEquals("conv-2", client.requests[2].context[AiChatRequest.CONTEXT_CONVERSATION_ID])
    }

    @Test
    fun `chatWithMemory without memory bean throws CONFIG_ERROR`() {
        val service = ChatService(RecordingClient("x"))

        val ex = assertThrows(AiChatException::class.java) {
            service.chatWithMemory("conv-1", "hi")
        }
        assertEquals(AiChatException.Code.CONFIG_ERROR, ex.code)
    }

    // ---------- P2：ragChat（§5.5） ----------

    @Test
    fun `ragChat injects retrieved knowledge into prompt`() {
        val client = RecordingClient("答：七天无理由")
        val vectorStore = SimpleVectorStore.builder(MockEmbeddingModel()).build()
        val documentService = DocumentService(vectorStore)
        documentService.storeDocuments(listOf(DocumentService.textToDocument("退货政策是什么")))
        val service = ChatService(client, documentService = documentService)

        val answer = service.ragChat("退货政策是什么", operation = "rag-test")

        assertEquals("答：七天无理由", answer)
        val prompt = client.requests.single().messages.single().content
        assertTrue(prompt.contains("退货政策是什么"))       // 原问题（检索命中同文本，确定性相似度 1.0）
        assertTrue(prompt.contains("知识片段"))              // RAG 模板
    }

    @Test
    fun `ragChat without vector store throws CONFIG_ERROR`() {
        val service = ChatService(RecordingClient("x"), documentService = DocumentService(null))

        val ex = assertThrows(AiChatException::class.java) {
            service.ragChat("hi")
        }
        assertEquals(AiChatException.Code.CONFIG_ERROR, ex.code)
    }
}
