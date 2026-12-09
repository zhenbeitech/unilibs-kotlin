package tech.zhenbei.unilibs.ai.router

import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.embedding.EmbeddingModel

import tech.zhenbei.unilibs.ai.provider.RateLimiter

/**
 * 模型路由端口（router 模块的核心抽象，设计 §13.1）——[AiProviderRegistry] 的接口缝，
 * 供 chat/embedding 门面依赖与测试替身实现。
 *
 * <p>路由三级优先级（§12.5）：请求显式 provider > operation 路由（配置源 routing 表）> default。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
interface AiModelRouter {

    /** 解析生效 provider 名（null → 默认）；未配置/不存在抛 IllegalStateException（CONFIG_ERROR 语义） */
    fun resolveName(provider: String?): String

    /**
     * 解析生效 provider 名：优先级 请求显式 provider > operation 路由 > default-provider。
     * 默认实现退化为 [resolveName]——测试替身无需感知 operation 路由。
     */
    fun resolveNameForOperation(provider: String?, operation: String?): String = resolveName(provider)

    /** 解析 provider 对应的 ChatModel */
    fun resolve(provider: String?): ChatModel

    /** provider 当前生效配置（含重试/超时/限流参数，随快照刷新变化）；无配置返回 null */
    fun modelConfig(provider: String?): AiModelConfig?

    /** provider 的限流器（rate-limit 配置时）；未配置返回 null（§12.2） */
    fun rateLimiterFor(provider: String): RateLimiter? = null

    /**
     * 解析 provider 对应的 EmbeddingModel（§5.2）：provider 未配置 embedding-model 时
     * 抛 IllegalStateException（CONFIG_ERROR 语义）。默认实现永远抛——测试替身按需覆写。
     */
    fun resolveEmbeddingForOperation(provider: String?, operation: String?): EmbeddingModel =
        throw IllegalStateException("no embedding model configured (provider needs embedding-model)")
}
