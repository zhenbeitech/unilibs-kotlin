package tech.zhenbei.unilibs.ai.embedding

import org.springframework.ai.document.Document
import org.springframework.ai.embedding.*

/**
 * [MockAiEmbeddingClient] 的 Spring AI `EmbeddingModel` 适配——mock 模式 + vectorstore
 * 启用时，SimpleVectorStore 的写入/检索链路无 key 可跑（设计 §5.2/§5.3）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class MockEmbeddingModel(
    private val client: AiEmbeddingClient = MockAiEmbeddingClient()
) : EmbeddingModel {

    override fun call(request: EmbeddingRequest): EmbeddingResponse {
        val vectors = client.embedAll(request.instructions, OPERATION)
        return EmbeddingResponse(
            vectors.mapIndexed { index, vector -> Embedding(vector, index) },
            EmbeddingResponseMetadata().apply { model = "mock-embedding-model" }
        )
    }

    override fun embed(document: Document): FloatArray =
        client.embed(document.text ?: "", OPERATION)

    private companion object {
        const val OPERATION = "mock-embedding"
    }
}
