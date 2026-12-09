package tech.zhenbei.unilibs.ai.router

import org.slf4j.LoggerFactory

import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.openai.OpenAiChatModel
import org.springframework.ai.openai.OpenAiChatOptions
import org.springframework.ai.openai.OpenAiEmbeddingModel
import org.springframework.ai.openai.OpenAiEmbeddingOptions

import tech.zhenbei.unilibs.ai.provider.RateLimiter
import tech.zhenbei.unilibs.ai.provider.TokenBucketRateLimiter

import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * 动态模型注册中心（设计 §13）——[AiModelRouter] 的默认实现。
 *
 * <p>配置从 [AiModelConfigSource] 加载（依赖反转：properties 兜底，业务侧实现 Bean 接管），
 * 持 volatile 快照；`refresh()` 全量重载 → 校验 → **仅重建配置有变化的 provider**（data class
 * 等值比较，未变者复用 ChatModel 与令牌桶实例，不重建连接）→ 原子替换。解析路径无锁读。
 *
 * <p>刷新语义：手动 [refresh] 校验失败抛出（调用方感知）；TTL 后台刷新失败记 warn 并**保留
 * 旧快照**（可用性优先）；首次加载失败 = 构造失败（启动 fail fast）。
 *
 * <p>SDK 层 HTTP 重试固定为 0——重试统一由 chat 门面按错误码分类执行（单一重试点）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class AiProviderRegistry(
    private val source: AiModelConfigSource,
    refreshIntervalMs: Long = DEFAULT_REFRESH_INTERVAL_MS
) : AiModelRouter, AutoCloseable {

    @Volatile
    private var state: State

    private val refreshExecutor: ScheduledExecutorService? =
        if (refreshIntervalMs > 0) {
            Executors.newSingleThreadScheduledExecutor { runnable ->
                Thread(runnable, THREAD_NAME).apply { isDaemon = true }
            }
        } else {
            null
        }

    init {
        state = buildState(source.load(), previous = null)
        refreshExecutor?.scheduleWithFixedDelay(
            { refreshSilently() }, refreshIntervalMs, refreshIntervalMs, TimeUnit.MILLISECONDS
        )
    }

    /** 手动刷新：立即重载配置快照；校验失败抛 IllegalStateException（旧快照保持生效） */
    @Synchronized
    fun refresh(): AiModelConfigs {
        val next = buildState(source.load(), previous = state)
        state = next
        return next.raw
    }

    /** 当前生效快照（管理界面/排障只读） */
    fun currentConfigs(): AiModelConfigs = state.raw

    /** 全部已启用 provider 名 */
    fun providerNames(): Set<String> = state.models.keys

    override fun close() {
        refreshExecutor?.shutdownNow()
    }

    // ---------- AiModelRouter ----------

    override fun resolveName(provider: String?): String {
        val name = provider ?: state.raw.defaultProvider
        ?: throw IllegalStateException("no AI provider configured (provide one via AiModelConfigSource)")
        require(state.models.containsKey(name)) {
            "unknown AI provider '$name'; configured providers: ${state.models.keys.sorted()}"
        }
        return name
    }

    /** operation 路由（§12.5）：显式 provider > routing[operation] > default */
    override fun resolveNameForOperation(provider: String?, operation: String?): String =
        resolveName(provider ?: operation?.let(state.raw.routing::get))

    override fun resolve(provider: String?): ChatModel = state.models.getValue(resolveName(provider))

    override fun modelConfig(provider: String?): AiModelConfig? =
        resolveNameOrNull(provider)?.let { state.activeConfigs[it] }

    override fun rateLimiterFor(provider: String): RateLimiter? = state.limiters[provider]

    /** embedding 走同一套路由优先级；provider 未配置 embedding-model 抛 CONFIG_ERROR 语义 */
    override fun resolveEmbeddingForOperation(provider: String?, operation: String?): EmbeddingModel {
        val name = resolveNameForOperation(provider, operation)
        return state.embeddingModels[name]
            ?: throw IllegalStateException(
                "AI provider '$name' has no embedding-model configured (add embeddingModel to its AiModelConfig)"
            )
    }

    private fun resolveNameOrNull(provider: String?): String? {
        val name = provider ?: state.raw.defaultProvider ?: return null
        return if (state.models.containsKey(name)) name else null
    }

    // ---------- 内部：快照构建 ----------

    private class State(
        val raw: AiModelConfigs,
        val activeConfigs: Map<String, AiModelConfig>,
        val models: Map<String, ChatModel>,
        val embeddingModels: Map<String, EmbeddingModel>,
        val limiters: Map<String, RateLimiter?>
    )

    private fun buildState(raw: AiModelConfigs, previous: State?): State {
        val active = raw.providers.filterValues { it.enabled }
        if (active.isNotEmpty()) {
            val default = raw.defaultProvider
            if (default.isNullOrBlank() || !active.containsKey(default)) {
                throw IllegalStateException(
                    "unilibs.ai.default-provider must reference an enabled provider when providers are configured; " +
                            "default=${default ?: "<missing>"}, providers=${active.keys.sorted()}"
                )
            }
            val unknownRoutes = raw.routing.entries.filter { !active.containsKey(it.value) }
            if (unknownRoutes.isNotEmpty()) {
                throw IllegalStateException(
                    "routing targets must reference enabled providers; unknown: " +
                            unknownRoutes.sortedBy { it.key }.joinToString { "${it.key} -> ${it.value}" }
                )
            }
        }
        active.values.forEach { config ->
            if (config.apiKey.isBlank()) {
                throw IllegalStateException(
                    "AI provider '${config.name}' has blank api-key (inject via environment, never commit plain text)"
                )
            }
        }

        val models = active.mapValues { (name, config) ->
            if (previous != null && previous.activeConfigs[name] == config) {
                previous.models.getValue(name)
            } else {
                buildChatModel(name, config)
            }
        }
        val embeddingModels = active.mapValues { (name, config) ->
            if (config.embeddingModel == null) {
                previous?.embeddingModels?.get(name)
            } else {
                previous?.takeIf { it.activeConfigs[name] == config }?.embeddingModels?.get(name)
                    ?: buildEmbeddingModel(config)
            }
        }.filterValues { it != null }.mapValues { it.value!! }
        val limiters = active.mapValues { (name, config) ->
            if (previous != null && previous.activeConfigs[name] == config) {
                previous.limiters.getValue(name)
            } else if (config.rateLimitRpm > 0) {
                TokenBucketRateLimiter(config.rateLimitRpm)
            } else {
                null
            }
        }
        return State(raw, active, models, embeddingModels, limiters)
    }

    private fun buildChatModel(name: String, config: AiModelConfig): ChatModel {
        val options = OpenAiChatOptions.builder()
            .baseUrl(joinBaseUrl(config.baseUrl, config.chatPath))
            .apiKey(config.apiKey)
            .model(config.model)
            .maxRetries(0)
            .timeout(Duration.ofMillis(config.timeoutMs))
            .apply {
                config.temperature?.let { temperature(it) }
                config.maxTokens?.let { maxTokens(it) }
            }
            .build()
        return OpenAiChatModel.builder()
            .options(options)
            .build()
    }

    private fun buildEmbeddingModel(config: AiModelConfig): EmbeddingModel {
        val options = OpenAiEmbeddingOptions.builder()
            .baseUrl(joinBaseUrl(config.baseUrl, config.chatPath))
            .apiKey(config.apiKey)
            .model(config.embeddingModel!!)
            .maxRetries(0)
            .timeout(Duration.ofMillis(config.timeoutMs))
            .build()
        return OpenAiEmbeddingModel.builder()
            .options(options)
            .build()
    }

    private fun refreshSilently() {
        try {
            refresh()
        } catch (ex: Exception) {
            logger.warn("AI model config refresh failed, keeping previous snapshot: {}", ex.message)
        }
    }

    internal companion object {

        private val logger = LoggerFactory.getLogger(AiProviderRegistry::class.java)
        private const val THREAD_NAME = "unilibs-ai-config-refresh"
        const val DEFAULT_REFRESH_INTERVAL_MS = 30_000L

        /** chat-path 尾部 `/chat/completions` 剥离后并入 base-url（embeddings 端点同前缀约定） */
        fun joinBaseUrl(baseUrl: String, chatPath: String): String {
            val suffix = "/chat/completions"
            require(chatPath.endsWith(suffix)) {
                "chat-path must end with '$suffix' (got '$chatPath')"
            }
            val prefix = chatPath.removeSuffix(suffix)
            return baseUrl.trimEnd('/') + prefix
        }
    }
}
