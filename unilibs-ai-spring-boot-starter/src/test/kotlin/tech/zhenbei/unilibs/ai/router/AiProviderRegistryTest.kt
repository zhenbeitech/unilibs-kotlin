package tech.zhenbei.unilibs.ai.router

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

/** 可变配置源：模拟业务侧改库后的下一次 load() */
private class MutableSource(configs: AiModelConfigs) : AiModelConfigSource {
    var current: AiModelConfigs = configs
    override fun load(): AiModelConfigs = current
}

class AiProviderRegistryTest {

    private fun config(name: String, model: String = "$name-model", enabled: Boolean = true) = AiModelConfig(
        name = name,
        enabled = enabled,
        apiKey = "key-$name",
        model = model
    )

    private fun configs(
        providers: List<AiModelConfig>,
        default: String? = providers.firstOrNull()?.name,
        routing: Map<String, String> = emptyMap()
    ) = AiModelConfigs(providers.associateBy { it.name }, default, routing)

    private fun registry(source: AiModelConfigSource): AiProviderRegistry =
        AiProviderRegistry(source, refreshIntervalMs = -1) // 测试关闭后台刷新

    @Test
    fun `operation routing precedence is explicit provider then routing then default`() {
        val registry = registry(
            MutableSource(
                configs(
                    listOf(config("a"), config("b")),
                    default = "a",
                    routing = mapOf("kefu-reply" to "b")
                )
            )
        )

        assertEquals("b", registry.resolveNameForOperation(null, "kefu-reply"))   // routing 命中
        assertEquals("a", registry.resolveNameForOperation("a", "kefu-reply"))    // 显式 provider 最高
        assertEquals("a", registry.resolveNameForOperation(null, "unknown-op"))   // 未命中 → default
        assertEquals("a", registry.resolveNameForOperation(null, null))
        registry.use { }
    }

    @Test
    fun `routing target must reference enabled provider`() {
        val source = MutableSource(configs(listOf(config("a")), routing = mapOf("op" to "no-such")))
        val ex = assertThrows(IllegalStateException::class.java) { registry(source) }
        assertEquals(true, ex.message.orEmpty().contains("routing targets"))
    }

    @Test
    fun `disabled provider is excluded from routing and default validation`() {
        val source = MutableSource(
            configs(
                listOf(config("a"), config("b", enabled = false)),
                default = "a",
                routing = mapOf("op" to "b") // 指向被禁用的 provider → 校验失败
            )
        )
        assertThrows(IllegalStateException::class.java) { registry(source) }

        val ok = registry(
            MutableSource(
                configs(
                    listOf(config("a"), config("b", enabled = false)),
                    default = "a"
                )
            )
        )
        assertEquals(setOf("a"), ok.providerNames())
        ok.use { }
    }

    @Test
    fun `blank api key fails fast`() {
        val bad = config("a").copy(apiKey = " ")
        assertThrows(IllegalStateException::class.java) {
            registry(MutableSource(configs(listOf(bad))))
        }
    }

    @Test
    fun `refresh picks up changed config from source`() {
        val source = MutableSource(configs(listOf(config("a", model = "v1"))))
        val registry = registry(source)

        assertEquals("a", registry.resolveNameForOperation(null, null))
        assertEquals("v1", registry.modelConfig("a")!!.model)

        // 业务侧"改库"：换模型 + 加 routing
        source.current = configs(
            listOf(config("a", model = "v2"), config("c")),
            default = "a",
            routing = mapOf("kefu-reply" to "c")
        )
        registry.refresh()

        assertEquals("v2", registry.modelConfig("a")!!.model)
        assertEquals("c", registry.resolveNameForOperation(null, "kefu-reply"))
        assertEquals(setOf("a", "c"), registry.providerNames())
        registry.use { }
    }

    @Test
    fun `refresh reuses model instance for unchanged provider`() {
        val source = MutableSource(configs(listOf(config("a"), config("b"))))
        val registry = registry(source)
        val modelA_BEFORE = registry.resolve("a")
        val modelB_BEFORE = registry.resolve("b")

        // 只改 b 的模型；a 配置不变
        source.current = configs(listOf(config("a"), config("b", model = "b-model-v2")))
        registry.refresh()

        assertTrue(registry.resolve("a") === modelA_BEFORE)   // 未变 → 复用实例
        assertTrue(registry.resolve("b") !== modelB_BEFORE)   // 已变 → 重建
        registry.use { }
    }

    @Test
    fun `failed refresh keeps previous snapshot`() {
        val source = MutableSource(configs(listOf(config("a"))))
        val registry = registry(source)
        val before = registry.modelConfig("a")!!.model

        // 改成非法配置（default 指向不存在的 provider）→ refresh 抛出
        source.current = configs(listOf(config("a")), default = "ghost")
        assertThrows(IllegalStateException::class.java) { registry.refresh() }

        // 旧快照仍在生效
        assertEquals(before, registry.modelConfig("a")!!.model)
        assertEquals(setOf("a"), registry.providerNames())
        registry.use { }
    }

    @Test
    fun `initial load failure fails construction`() {
        val source = object : AiModelConfigSource {
            override fun load(): AiModelConfigs = throw IllegalStateException("db down")
        }
        assertThrows(IllegalStateException::class.java) { registry(source) }
    }

    @Test
    fun `rate limiter is built only when configured`() {
        val limited = config("a").copy(rateLimitRpm = 60)
        val unlimited = config("b")
        val registry = registry(MutableSource(configs(listOf(limited, unlimited), default = "a")))

        assertNotNull(registry.rateLimiterFor("a"))
        assertNull(registry.rateLimiterFor("b"))
        assertNull(registry.rateLimiterFor("nonexistent"))
        registry.use { }
    }
}
