package tech.zhenbei.unilibs.ai.embedding

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.metadata.DefaultUsage
import org.springframework.ai.document.Document
import org.springframework.ai.embedding.*
import tech.zhenbei.unilibs.ai.observation.AiCallListener
import tech.zhenbei.unilibs.ai.observation.AiCallRecord
import tech.zhenbei.unilibs.ai.router.AiModelConfig
import tech.zhenbei.unilibs.ai.router.AiModelRouter

class AiEmbeddingClientTest {

    private class FakeEmbeddingModel : EmbeddingModel {
        val requests = mutableListOf<EmbeddingRequest>()

        override fun call(request: EmbeddingRequest): EmbeddingResponse {
            requests.add(request)
            return EmbeddingResponse(
                request.instructions.mapIndexed { index, _ ->
                    Embedding(
                        FloatArray(3) { (index + it).toFloat() },
                        index
                    )
                },
                EmbeddingResponseMetadata("fake-embedding-model", DefaultUsage(7, 0))
            )
        }

        override fun embed(document: Document): FloatArray = FloatArray(3)
    }

    private class FakeRouter(private val embeddingModel: EmbeddingModel?) : AiModelRouter {
        override fun resolveName(provider: String?): String = "fake"
        override fun resolve(provider: String?) = throw UnsupportedOperationException()
        override fun modelConfig(provider: String?): AiModelConfig? = null
        override fun resolveEmbeddingForOperation(provider: String?, operation: String?): EmbeddingModel =
            embeddingModel ?: throw IllegalStateException("no embedding model configured")
    }

    private class RecordingListener : AiCallListener {
        val records = mutableListOf<AiCallRecord>()
        override fun onCall(record: AiCallRecord) {
            records.add(record)
        }
    }

    @Test
    fun `default client embeds texts and emits record with prompt tokens`() {
        val model = FakeEmbeddingModel()
        val listener = RecordingListener()
        val client = DefaultAiEmbeddingClient(FakeRouter(model), listOf(listener))

        val vectors = client.embedAll(listOf("你好", "世界"), "knowledge-embed")

        assertEquals(2, vectors.size)
        assertEquals(listOf(0f, 1f, 2f), vectors[0].toList())
        assertEquals(1, model.requests.size)
        assertEquals(listOf("你好", "世界"), model.requests.first().instructions)
        assertEquals(1, listener.records.size)
        val record = listener.records.first()
        assertTrue(record.success)
        assertEquals("knowledge-embed", record.operation)
        assertEquals("fake", record.provider)
        assertEquals("fake-embedding-model", record.model)
        assertEquals(7, record.promptTokens)
        assertEquals(0, record.completionTokens)
    }

    @Test
    fun `default client surfaces CONFIG_ERROR semantics when provider has no embedding model`() {
        val client = DefaultAiEmbeddingClient(FakeRouter(embeddingModel = null))

        val ex = assertThrows(IllegalStateException::class.java) {
            client.embedAll(listOf("x"), "op")
        }
        assertTrue(ex.message.orEmpty().contains("no embedding model"))
    }

    @Test
    fun `business context propagates into embedding record`() {
        val model = FakeEmbeddingModel()
        val listener = RecordingListener()
        val client = DefaultAiEmbeddingClient(FakeRouter(model), listOf(listener))

        client.embedAll(listOf("知识片段"), "knowledge-embed", null, mapOf("enterpriseId" to "9527"))

        assertEquals(mapOf("enterpriseId" to "9527"), listener.records.first().context)
    }

    @Test
    fun `empty input short-circuits without touching model`() {
        val model = FakeEmbeddingModel()
        val client = DefaultAiEmbeddingClient(FakeRouter(model))

        assertTrue(client.embedAll(emptyList(), "op").isEmpty())
        assertTrue(model.requests.isEmpty())
    }

    @Test
    fun `mock client is deterministic with fixed dimension`() {
        val client = MockAiEmbeddingClient()

        val a1 = client.embed("同一段文本", "op")
        val a2 = client.embed("同一段文本", "op")
        val b = client.embed("另一段文本", "op")

        assertEquals(a1.toList(), a2.toList()) // 同文本同向量
        assertEquals(64, a1.size)
        assertTrue(a1.toList() != b.toList()) // 不同文本不同向量
    }

    @Test
    fun `mock spring embedding model adapter indexes results`() {
        val model = MockEmbeddingModel()
        val response = model.call(
            org.springframework.ai.embedding.EmbeddingRequest(
                listOf("a", "b"),
                org.springframework.ai.embedding.EmbeddingOptions.builder().build()
            )
        )

        assertEquals(2, response.results.size)
        assertEquals(0, response.results[0].index)
        assertEquals(1, response.results[1].index)
        assertEquals(64, response.results[0].output.size)
    }
}
