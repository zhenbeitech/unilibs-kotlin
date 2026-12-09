package tech.zhenbei.unilibs.ai.embedding

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Mock Embedding 门面（设计 §5.2）：确定性哈希向量——同文本同向量，CI 的向量检索链路
 * （写入→相似检索→ragChat）无 key 可跑。维度固定 [DIMENSION]，语义相似性不保证
 * （mock 只验证链路结构，不验证检索质量）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class MockAiEmbeddingClient : AiEmbeddingClient {

    override fun embed(text: String, operation: String): FloatArray = vectorOf(text)

    override fun embedAll(texts: List<String>, operation: String): List<FloatArray> =
        texts.map(::vectorOf)

    override fun embedAll(texts: List<String>, operation: String, provider: String?): List<FloatArray> =
        texts.map(::vectorOf)

    override fun embedAll(
        texts: List<String>,
        operation: String,
        provider: String?,
        context: Map<String, String>
    ): List<FloatArray> = texts.map(::vectorOf)

    private fun vectorOf(text: String): FloatArray {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(StandardCharsets.UTF_8))
        return FloatArray(DIMENSION) { i -> ((digest[i % digest.size].toInt() and 0xFF) - 128) / 128f }
    }

    private companion object {
        const val DIMENSION = 64
    }
}
