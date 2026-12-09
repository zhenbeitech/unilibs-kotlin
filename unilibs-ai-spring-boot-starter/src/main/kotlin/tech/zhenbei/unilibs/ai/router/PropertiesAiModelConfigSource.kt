package tech.zhenbei.unilibs.ai.router

import tech.zhenbei.unilibs.ai.properties.UniAiProperties

/**
 * 内置源①：`unilibs.ai.*` properties → 配置快照（默认源，行为与静态版完全兼容）。
 * 纯映射不做校验——校验统一发生在 [AiProviderRegistry] 的快照构建期。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class PropertiesAiModelConfigSource(
    private val properties: UniAiProperties
) : AiModelConfigSource {

    override fun load(): AiModelConfigs = AiModelConfigs(
        providers = properties.providers.mapValues { (name, p) ->
            AiModelConfig(
                name = name,
                enabled = true,
                baseUrl = p.baseUrl,
                apiKey = p.apiKey,
                chatPath = p.chatPath,
                model = p.model,
                embeddingModel = p.embeddingModel,
                temperature = p.temperature,
                maxTokens = p.maxTokens,
                timeoutMs = p.timeoutMs,
                retryMaxAttempts = p.retry.maxAttempts,
                retryBackoffInitialMs = p.retry.backoffInitialMs,
                rateLimitRpm = p.rateLimit?.requestsPerMinute ?: 0L
            )
        },
        defaultProvider = properties.defaultProvider,
        routing = properties.routing
    )
}
