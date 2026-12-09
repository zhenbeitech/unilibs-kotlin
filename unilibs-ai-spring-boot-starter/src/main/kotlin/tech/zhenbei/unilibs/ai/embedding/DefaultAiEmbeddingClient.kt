package tech.zhenbei.unilibs.ai.embedding

import org.springframework.ai.embedding.EmbeddingOptions
import org.springframework.ai.embedding.EmbeddingRequest
import org.springframework.ai.embedding.EmbeddingResponse
import tech.zhenbei.unilibs.ai.observation.AiCallEmitter
import tech.zhenbei.unilibs.ai.observation.AiCallListener
import tech.zhenbei.unilibs.ai.observation.AiCallRecord
import tech.zhenbei.unilibs.ai.router.AiModelRouter
import java.util.concurrent.TimeUnit

/**
 * Embedding 门面默认实现（设计 §5.2）：per-provider `OpenAiEmbeddingModel`（registry 构建，
 * `providers.<name>.embedding-model` 未配置的 provider 调用即抛 CONFIG_ERROR）、
 * operation 路由、限流复用、AiCallRecord 发布。SDK 层 maxRetries=0，本层不做重试
 * （embedding 失败重试价值低，消费方按批次自行决定）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class DefaultAiEmbeddingClient(
    private val registry: AiModelRouter,
    listeners: List<AiCallListener> = emptyList()
) : AiEmbeddingClient {

    private val emitter = AiCallEmitter(listeners)

    override fun embed(text: String, operation: String): FloatArray =
        embedAll(listOf(text), operation, null, emptyMap()).first()

    override fun embedAll(texts: List<String>, operation: String): List<FloatArray> =
        embedAll(texts, operation, null, emptyMap())

    override fun embedAll(texts: List<String>, operation: String, provider: String?): List<FloatArray> =
        embedAll(texts, operation, provider, emptyMap())

    override fun embedAll(
        texts: List<String>,
        operation: String,
        provider: String?,
        context: Map<String, String>
    ): List<FloatArray> {
        if (texts.isEmpty()) return emptyList()
        val providerName = registry.resolveNameForOperation(provider, operation)
        val model = registry.resolveEmbeddingForOperation(provider, operation)
        val limiter = registry.rateLimiterFor(providerName)
        val startedAt = System.nanoTime()
        try {
            limiter?.acquire()
            val response: EmbeddingResponse = model.call(EmbeddingRequest(texts, EmbeddingOptions.builder().build()))
            val vectors = response.results.map { it.output }
            val usage = response.metadata.usage
            // 网关可能缺省 model 字段——显式可空化兜底（同 chat 侧约定）
            val rawModel: String? = response.metadata.model
            emit(
                operation, providerName, rawModel ?: "unknown",
                usage.promptTokens, sinceMs(startedAt), texts, context
            )
            return vectors
        } catch (ex: Exception) {
            val code = when (ex) {
                is tech.zhenbei.unilibs.ai.client.AiChatException -> ex.code.name
                else -> tech.zhenbei.unilibs.ai.client.AiChatException.Code.PROVIDER_ERROR.name
            }
            emit(operation, providerName, "unknown", 0, sinceMs(startedAt), texts, context, code)
            throw ex
        }
    }

    private fun emit(
        operation: String,
        provider: String,
        model: String,
        promptTokens: Int,
        latencyMs: Long,
        texts: List<String>,
        context: Map<String, String>,
        errorCode: String? = null
    ) {
        emitter.emit(
            AiCallRecord(
                operation = operation,
                provider = provider,
                model = model,
                success = errorCode == null,
                errorCode = errorCode,
                promptTokens = promptTokens,
                completionTokens = 0,
                latencyMs = latencyMs,
                attempts = 1,
                promptDigest = AiCallRecord.digestOf(texts.firstOrNull().orEmpty()),
                timestamp = System.currentTimeMillis(),
                context = context
            )
        )
    }

    private fun sinceMs(startedAt: Long): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
}
