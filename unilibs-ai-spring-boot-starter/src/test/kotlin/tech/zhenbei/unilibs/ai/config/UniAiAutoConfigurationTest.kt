package tech.zhenbei.unilibs.ai.config

import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.assertj.AssertableApplicationContext
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tech.zhenbei.unilibs.ai.client.AiBatchExecutor
import tech.zhenbei.unilibs.ai.client.AiChatClient
import tech.zhenbei.unilibs.ai.client.DefaultAiChatClient
import tech.zhenbei.unilibs.ai.client.MockAiChatClient
import tech.zhenbei.unilibs.ai.embedding.AiEmbeddingClient
import tech.zhenbei.unilibs.ai.embedding.MockAiEmbeddingClient
import tech.zhenbei.unilibs.ai.embedding.MockEmbeddingModel
import tech.zhenbei.unilibs.ai.observation.AiCallListener
import tech.zhenbei.unilibs.ai.observation.MicrometerAiCallListener
import tech.zhenbei.unilibs.ai.router.AiModelConfig
import tech.zhenbei.unilibs.ai.router.AiModelConfigSource
import tech.zhenbei.unilibs.ai.router.AiModelConfigs
import tech.zhenbei.unilibs.ai.router.AiProviderRegistry
import tech.zhenbei.unilibs.ai.service.ChatService

/**
 * 装配测试（ApplicationContextRunner，无真实网络）——验证 imports 注册生效与设计 §6/§12.6 的
 * 全部装配规则。
 */
class UniAiAutoConfigurationTest {

    private val runner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(UniAiAutoConfiguration::class.java))

    @Test
    fun `auto configuration is registered via imports and registers registry only`() {
        runner.run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(AiProviderRegistry::class.java)
            assertThat(context).doesNotHaveBean(AiChatClient::class.java)
            assertThat(context).doesNotHaveBean(ChatService::class.java)
        }
    }

    @Test
    fun `mock enabled registers MockAiChatClient without providers`() {
        runner.withPropertyValues(
            "unilibs.ai.mock.enabled=true",
            "unilibs.ai.mock.response=hi"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(AiChatClient::class.java)
            assertThat(context.getBean(AiChatClient::class.java)).isInstanceOf(MockAiChatClient::class.java)
            assertThat(context).hasSingleBean(ChatService::class.java)
            assertThat(context).hasSingleBean(AiBatchExecutor::class.java)
        }
    }

    @Test
    fun `configured provider registers DefaultAiChatClient`() {
        runner.withPropertyValues(
            "unilibs.ai.default-provider=zhipu",
            "unilibs.ai.providers.zhipu.base-url=https://open.bigmodel.cn/api/paas",
            "unilibs.ai.providers.zhipu.api-key=dummy-key",
            "unilibs.ai.providers.zhipu.chat-path=/v4/chat/completions",
            "unilibs.ai.providers.zhipu.model=glm-4-flash"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(AiChatClient::class.java)
            assertThat(context.getBean(AiChatClient::class.java)).isInstanceOf(DefaultAiChatClient::class.java)
            assertThat(context.getBean(AiProviderRegistry::class.java).providerNames()).containsExactly("zhipu")
        }
    }

    @Test
    fun `enabled=false disables whole starter`() {
        runner.withPropertyValues(
            "unilibs.ai.enabled=false",
            "unilibs.ai.mock.enabled=true"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).doesNotHaveBean(AiProviderRegistry::class.java)
            assertThat(context).doesNotHaveBean(AiChatClient::class.java)
        }
    }

    @Test
    fun `default-provider must reference existing provider key - fail fast`() {
        runner.withPropertyValues(
            "unilibs.ai.default-provider=missing-one",
            "unilibs.ai.providers.zhipu.base-url=https://open.bigmodel.cn/api/paas",
            "unilibs.ai.providers.zhipu.api-key=dummy-key"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasFailed()
            assertThat(context.startupFailure)
                .hasMessageContaining("default-provider")
        }
    }

    @Test
    fun `blank api-key fails fast`() {
        runner.withPropertyValues(
            "unilibs.ai.default-provider=zhipu",
            "unilibs.ai.providers.zhipu.base-url=https://open.bigmodel.cn/api/paas",
            "unilibs.ai.providers.zhipu.api-key="
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasFailed()
            assertThat(context.startupFailure).hasMessageContaining("api-key")
        }
    }

    // ---------- P1 装配（§12.6） ----------

    @Test
    fun `batch executor absent when no chat client`() {
        runner.run { context: AssertableApplicationContext ->
            assertThat(context).doesNotHaveBean(AiChatClient::class.java)
            assertThat(context).doesNotHaveBean(AiBatchExecutor::class.java)
        }
    }

    @Test
    fun `micrometer bridge registered when MeterRegistry present and disabled by observation flag`() {
        val withRegistry = runner.withPropertyValues("unilibs.ai.mock.enabled=true")
            .withUserConfiguration(MeterRegistryConfig::class.java)
        withRegistry.run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(MeterRegistry::class.java)
            assertThat(context.getBeansOfType(AiCallListener::class.java)).containsKey("micrometerAiCallListener")
            assertThat(context.getBean("micrometerAiCallListener")).isInstanceOf(MicrometerAiCallListener::class.java)
        }

        withRegistry.withPropertyValues("unilibs.ai.observation.enabled=false")
            .run { context: AssertableApplicationContext ->
                assertThat(context.getBeansOfType(AiCallListener::class.java)).doesNotContainKey("micrometerAiCallListener")
            }
    }

    @Test
    fun `observation disabled injects no listeners into client`() {
        // 无 MeterRegistry、observation.enabled=false → client 持空监听列表（不发布记录）
        runner.withPropertyValues(
            "unilibs.ai.mock.enabled=true",
            "unilibs.ai.observation.enabled=false"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(AiChatClient::class.java)
            assertThat(context.getBeansOfType(AiCallListener::class.java)).isEmpty()
        }
    }

    @Configuration
    private class MeterRegistryConfig {
        @Bean
        fun meterRegistry(): MeterRegistry = SimpleMeterRegistry()
    }

    // ---------- P2 装配（§5.6） ----------

    @Test
    fun `mock mode with vectorstore enabled wires embedding chain`() {
        runner.withPropertyValues(
            "unilibs.ai.mock.enabled=true",
            "unilibs.ai.vectorstore.enabled=true"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(AiEmbeddingClient::class.java)
            assertThat(context.getBean(AiEmbeddingClient::class.java)).isInstanceOf(MockAiEmbeddingClient::class.java)
            assertThat(context).hasSingleBean(EmbeddingModel::class.java)
            assertThat(context.getBean(EmbeddingModel::class.java)).isInstanceOf(MockEmbeddingModel::class.java)
            assertThat(context).hasSingleBean(VectorStore::class.java)
        }
    }

    @Test
    fun `vectorstore disabled registers no vector store and no embedding chain`() {
        runner.withPropertyValues("unilibs.ai.mock.enabled=true").run { context: AssertableApplicationContext ->
            assertThat(context).doesNotHaveBean(VectorStore::class.java)
            assertThat(context).doesNotHaveBean(EmbeddingModel::class.java)
        }
    }

    @Test
    fun `vectorstore type pgvector fails fast instead of building memory store`() {
        runner.withPropertyValues(
            "unilibs.ai.mock.enabled=true",
            "unilibs.ai.vectorstore.enabled=true",
            "unilibs.ai.vectorstore.type=pgvector"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasFailed()
            assertThat(context.startupFailure).hasMessageContaining("not auto-configured")
        }
    }

    @Test
    fun `memory enabled registers ChatMemory and wires ChatService`() {
        runner.withPropertyValues(
            "unilibs.ai.mock.enabled=true",
            "unilibs.ai.memory.enabled=true",
            "unilibs.ai.memory.max-messages=8"
        ).run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(ChatMemory::class.java)
            assertThat(context).hasSingleBean(ChatService::class.java)
        }
    }

    @Test
    fun `memory disabled registers ChatService without ChatMemory`() {
        runner.withPropertyValues("unilibs.ai.mock.enabled=true").run { context: AssertableApplicationContext ->
            assertThat(context).doesNotHaveBean(ChatMemory::class.java)
            assertThat(context).hasSingleBean(ChatService::class.java)
        }
    }

    // ---------- §13 动态配置（依赖反转） ----------

    @Test
    fun `consumer provided config source takes over properties fallback`() {
        runner.withPropertyValues(
            // yml 声明的 provider 与业务源不同——业务源必须胜出
            "unilibs.ai.default-provider=zhipu",
            "unilibs.ai.providers.zhipu.base-url=https://open.bigmodel.cn/api/paas",
            "unilibs.ai.providers.zhipu.api-key=dummy-key",
            "unilibs.ai.config.refresh-interval-ms=-1"
        ).withUserConfiguration(ConsumerSourceConfig::class.java).run { context: AssertableApplicationContext ->
            assertThat(context).hasSingleBean(AiModelConfigSource::class.java)
            assertThat(context.getBean(AiModelConfigSource::class.java))
                .isNotInstanceOf(tech.zhenbei.unilibs.ai.router.PropertiesAiModelConfigSource::class.java)
            val registry = context.getBean(AiProviderRegistry::class.java)
            assertThat(registry.providerNames()).containsExactly("from-business-db")
        }
    }

    @Configuration
    private class ConsumerSourceConfig {
        @Bean
        fun businessConfigSource(): AiModelConfigSource = AiModelConfigSource {
            AiModelConfigs(
                providers = mapOf(
                    "from-business-db" to AiModelConfig(name = "from-business-db", apiKey = "k", model = "m")
                ),
                defaultProvider = "from-business-db",
                routing = emptyMap()
            )
        }
    }
}
