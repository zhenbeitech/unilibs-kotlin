package tech.zhenbei.unilibs.ai.config

import io.micrometer.core.instrument.MeterRegistry
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.memory.ChatMemoryRepository
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.vectorstore.SimpleVectorStore
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.beans.factory.ObjectProvider
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Conditional
import tech.zhenbei.unilibs.ai.client.*
import tech.zhenbei.unilibs.ai.embedding.AiEmbeddingClient
import tech.zhenbei.unilibs.ai.embedding.DefaultAiEmbeddingClient
import tech.zhenbei.unilibs.ai.embedding.MockAiEmbeddingClient
import tech.zhenbei.unilibs.ai.embedding.MockEmbeddingModel
import tech.zhenbei.unilibs.ai.guard.AiGuardrail
import tech.zhenbei.unilibs.ai.observation.AiCallListener
import tech.zhenbei.unilibs.ai.observation.MicrometerAiCallListener
import tech.zhenbei.unilibs.ai.properties.UniAiProperties
import tech.zhenbei.unilibs.ai.router.AiModelConfigSource
import tech.zhenbei.unilibs.ai.router.AiProviderRegistry
import tech.zhenbei.unilibs.ai.router.PropertiesAiModelConfigSource
import tech.zhenbei.unilibs.ai.service.ChatService
import tech.zhenbei.unilibs.ai.service.DocumentService

/**
 * UniLibs AI 自动配置（v2，P0-P2）。
 *
 * <p>装配规则（设计 §6 + §12.6 + §5.6）：
 * <ul>
 *   <li>注册于 `META-INF/spring/...AutoConfiguration.imports`；无 `@ConditionalOnWebApplication`；
 *       `unilibs.ai.enabled=false` 整体退出；所有 Bean 可被消费方覆盖；</li>
 *   <li>chat/embedding 门面：mock.enabled=true 注册 Mock 实现，否则已配置 provider 时注册真实实现；</li>
 *   <li>观测：全部 [AiCallListener] Bean 注入 client（observation.enabled=false 不注入）；
 *       MeterRegistry 在场自动加 Micrometer 桥；</li>
 *   <li>护栏：全部 [AiGuardrail] Bean 注入 client（无关闭开关——安全件下线即移除 Bean）；</li>
 *   <li>批量：门面在场时自动装配 [AiBatchExecutor]；</li>
 *   <li>P2 知识/记忆（默认全关）：vectorstore.enabled → EmbeddingModel + SimpleVectorStore；
 *       memory.enabled → ChatMemory（jdbc 消费方自给 Repository Bean）。</li>
 * </ul>
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
@AutoConfiguration
@ConditionalOnClass(ChatModel::class)
@ConditionalOnProperty(prefix = "unilibs.ai", name = ["enabled"], havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(UniAiProperties::class)
class UniAiAutoConfiguration {

    /**
     * 配置源（依赖反转点，§13）：业务侧注册 AiModelConfigSource Bean（如读自家 DB/配置中心）
     * 即接管；否则 properties 静态快照兜底（行为与旧版兼容）。
     */
    @Bean
    @ConditionalOnMissingBean(AiModelConfigSource::class)
    fun propertiesAiModelConfigSource(properties: UniAiProperties): AiModelConfigSource =
        PropertiesAiModelConfigSource(properties)

    /** 动态注册中心：快照原子切换 + 模型实例复用 + TTL 后台刷新（§13.2） */
    @Bean
    @ConditionalOnMissingBean
    fun aiProviderRegistry(
        source: AiModelConfigSource,
        properties: UniAiProperties
    ): AiProviderRegistry = AiProviderRegistry(source, properties.config.refreshIntervalMs)

    /** MeterRegistry 在场（消费方带 actuator）时的指标桥；observation.enabled=false 不装 */
    @Bean
    @ConditionalOnClass(MeterRegistry::class)
    @ConditionalOnBean(MeterRegistry::class)
    @ConditionalOnProperty(
        prefix = "unilibs.ai.observation",
        name = ["enabled"],
        havingValue = "true",
        matchIfMissing = true
    )
    fun micrometerAiCallListener(meterRegistry: MeterRegistry): AiCallListener =
        MicrometerAiCallListener(meterRegistry)

    @Bean
    @ConditionalOnMissingBean(AiChatClient::class)
    @ConditionalOnProperty(prefix = "unilibs.ai.mock", name = ["enabled"], havingValue = "true")
    fun mockAiChatClient(
        properties: UniAiProperties,
        listeners: ObjectProvider<AiCallListener>,
        guardrails: ObjectProvider<AiGuardrail>
    ): AiChatClient = MockAiChatClient(
        properties.mock,
        activeListeners(properties, listeners),
        guardrails.orderedStream().toList()
    )

    @Bean
    @ConditionalOnMissingBean(AiChatClient::class)
    @ConditionalOnProperty(prefix = "unilibs.ai.mock", name = ["enabled"], havingValue = "false", matchIfMissing = true)
    @Conditional(AiProviderConfiguredCondition::class)
    fun defaultAiChatClient(
        registry: AiProviderRegistry,
        properties: UniAiProperties,
        listeners: ObjectProvider<AiCallListener>,
        guardrails: ObjectProvider<AiGuardrail>
    ): AiChatClient = DefaultAiChatClient(
        registry,
        activeListeners(properties, listeners),
        guardrails.orderedStream().toList()
    )

    // ---------- P2：Embedding 门面（§5.2） ----------

    @Bean
    @ConditionalOnMissingBean(AiEmbeddingClient::class)
    @ConditionalOnProperty(prefix = "unilibs.ai.mock", name = ["enabled"], havingValue = "true")
    fun mockAiEmbeddingClient(): AiEmbeddingClient = MockAiEmbeddingClient()

    @Bean
    @ConditionalOnMissingBean(AiEmbeddingClient::class)
    @ConditionalOnProperty(prefix = "unilibs.ai.mock", name = ["enabled"], havingValue = "false", matchIfMissing = true)
    @Conditional(AiProviderConfiguredCondition::class)
    fun defaultAiEmbeddingClient(
        registry: AiProviderRegistry,
        properties: UniAiProperties,
        listeners: ObjectProvider<AiCallListener>
    ): AiEmbeddingClient = DefaultAiEmbeddingClient(registry, activeListeners(properties, listeners))

    /** 向 Spring AI 侧暴露默认 EmbeddingModel（SimpleVectorStore 需要；mock 模式下为确定性替身） */
    @Bean
    @ConditionalOnMissingBean(EmbeddingModel::class)
    @ConditionalOnProperty(prefix = "unilibs.ai.vectorstore", name = ["enabled"], havingValue = "true")
    fun aiEmbeddingModel(properties: UniAiProperties, registry: AiProviderRegistry): EmbeddingModel =
        if (properties.mock.enabled) {
            MockEmbeddingModel()
        } else {
            registry.resolveEmbeddingForOperation(null, null)
        }

    // ---------- P2：向量库（§5.3；pgvector 消费方自给 VectorStore Bean） ----------

    @Bean
    @ConditionalOnMissingBean(VectorStore::class)
    @ConditionalOnBean(EmbeddingModel::class)
    @ConditionalOnProperty(prefix = "unilibs.ai.vectorstore", name = ["enabled"], havingValue = "true")
    fun simpleVectorStore(properties: UniAiProperties, embeddingModel: EmbeddingModel): VectorStore {
        val type = properties.vectorstore.type
        check(type.equals("memory", ignoreCase = true)) {
            "unilibs.ai.vectorstore.type='$type' is not auto-configured by the framework; " +
                    "provide your own VectorStore bean (e.g. PgVectorStore) and keep enabled=false"
        }
        return SimpleVectorStore.builder(embeddingModel).build()
    }

    // ---------- P2：会话记忆（§5.4） ----------

    @Bean
    @ConditionalOnMissingBean(ChatMemory::class)
    @ConditionalOnProperty(prefix = "unilibs.ai.memory", name = ["enabled"], havingValue = "true")
    fun chatMemory(
        properties: UniAiProperties,
        repository: ObjectProvider<ChatMemoryRepository>
    ): ChatMemory = MessageWindowChatMemory.builder()
        .chatMemoryRepository(repository.ifAvailable ?: InMemoryChatMemoryRepository())
        .maxMessages(properties.memory.maxMessages)
        .build()

    // ---------- 便利层 ----------

    /** 批量执行入口（§12.2）：并发封顶 + 逐项隔离失败 */
    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(AiChatClient::class)
    fun aiBatchExecutor(
        aiChatClient: AiChatClient,
        properties: UniAiProperties
    ): AiBatchExecutor = DefaultAiBatchExecutor(aiChatClient, properties.concurrency.maxConcurrent)

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(AiChatClient::class)
    fun chatService(
        aiChatClient: AiChatClient,
        chatMemory: ObjectProvider<ChatMemory>,
        documentService: ObjectProvider<DocumentService>
    ): ChatService = ChatService(aiChatClient, chatMemory.ifAvailable, documentService.ifAvailable)

    @Bean
    @ConditionalOnMissingBean
    fun documentService(vectorStore: ObjectProvider<VectorStore>): DocumentService =
        DocumentService(vectorStore.ifAvailable)

    private fun activeListeners(
        properties: UniAiProperties,
        listeners: ObjectProvider<AiCallListener>
    ): List<AiCallListener> =
        if (properties.observation.enabled) listeners.orderedStream().toList() else emptyList()
}
