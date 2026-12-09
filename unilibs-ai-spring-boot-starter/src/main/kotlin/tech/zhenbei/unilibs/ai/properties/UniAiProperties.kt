package tech.zhenbei.unilibs.ai.properties

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * UniLibs AI Properties（v2，2026-09-02 重构）。
 *
 * <p>命名 provider 多实例：所有 provider 走 OpenAI 兼容协议（`chat-path` 兼容各网关路径差异，
 * 约定必须以 `/chat/completions` 结尾，其余前缀部分并入 base-url）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
@ConfigurationProperties(prefix = "unilibs.ai")
class UniAiProperties {

    /** 总开关：false 时整个 starter 静默退出（不注册任何 Bean） */
    var enabled: Boolean = true

    /** 默认 provider 名（请求未显式指定 provider 时的路由目标）。providers 非空时必填，缺失 fail fast */
    var defaultProvider: String? = null

    /** operation → provider 路由表（P1，设计 §12.5）。优先级：请求显式 provider > 本表 > default-provider */
    var routing: Map<String, String> = emptyMap()

    /** 命名 provider 集合，key 为 provider 名 */
    var providers: Map<String, ProviderProperties> = emptyMap()

    /** 批量执行并发控制（P1，设计 §12.2） */
    var concurrency: ConcurrencyProperties = ConcurrencyProperties()

    /** 模型配置动态刷新（§13：配置源依赖反转 + TTL 缓存） */
    var config: ConfigProperties = ConfigProperties()

    /** Mock 模式（CI 无 key 全链路） */
    var mock: MockProperties = MockProperties()

    /** 观测（事件 + 指标 + 日志摘要） */
    var observation: ObservationProperties = ObservationProperties()

    /** 向量库（可选能力，默认关） */
    var vectorstore: VectorStoreProperties = VectorStoreProperties()

    /** 会话记忆（可选能力，默认关） */
    var memory: MemoryProperties = MemoryProperties()

    /** 单个命名 provider 的连接与默认参数 */
    class ProviderProperties {

        /** OpenAI 兼容服务根地址，如 `https://open.bigmodel.cn/api/paas` */
        var baseUrl: String = "https://api.openai.com"

        /** API key；环境变量注入，禁止明文落配置文件 */
        var apiKey: String = ""

        /** 完整 chat 路径，默认 `/v1/chat/completions`；以 `/chat/completions` 结尾，
         *  其余前缀并入 base-url（如智谱 `/v4/chat/completions`） */
        var chatPath: String = "/v1/chat/completions"

        /** 默认模型名，请求可逐次覆盖 */
        var model: String = "gpt-4o-mini"

        /** Embedding 模型名（P2，设计 §5.2）；null=该 provider 不提供 embedding */
        var embeddingModel: String? = null

        /** 默认温度，可空 */
        var temperature: Double? = null

        /** 默认 max tokens，可空 */
        var maxTokens: Int? = null

        /** 单次调用超时（连接+读取），毫秒 */
        var timeoutMs: Long = 30_000

        /** 重试（框架层分类重试，仅作用于可重试错误码） */
        var retry: RetryProperties = RetryProperties()

        /** 限流（P1，设计 §12.2）；进程内令牌桶，多实例部署按实例数折算 rpm */
        var rateLimit: RateLimitProperties? = null
    }

    class RetryProperties {
        /** 最大尝试次数（含首次） */
        var maxAttempts: Int = 2

        /** 指数退避初始间隔，毫秒 */
        var backoffInitialMs: Long = 500
    }

    class RateLimitProperties {
        /** 每分钟最大请求数（>0 生效；0/null 不限流） */
        var requestsPerMinute: Long = 0
    }

    class ConcurrencyProperties {
        /** 批量执行最大并发数（虚拟线程之上的防雪崩闸，默认 4；真实瓶颈是 provider RPM） */
        var maxConcurrent: Int = 4
    }

    class ConfigProperties {
        /**
         * 配置快照后台刷新间隔（毫秒）。业务侧改配置源（如 DB）后最长本间隔生效，无需重启；
         * ≤0 关闭后台刷新，仅手动 AiProviderRegistry.refresh()。默认 30s。
         */
        var refreshIntervalMs: Long = 30_000
    }

    class MockProperties {
        /** true 时以 MockAiChatClient 替换全部真实实现 */
        var enabled: Boolean = false

        /** fixed=固定响应；script=按脚本回放 */
        var mode: String = "fixed"

        /** fixed 模式的固定响应体 */
        var response: String = ""

        /** script 模式脚本位置（classpath: 或 file:） */
        var scriptFile: String? = null
    }

    class ObservationProperties {
        /** 发布 AiCallRecord 事件 + Micrometer 指标 */
        var enabled: Boolean = true

        /** 日志只落 prompt 摘要（前 64 字 + 长度），全文不进日志 */
        var logPromptDigest: Boolean = true
    }

    class VectorStoreProperties {
        var enabled: Boolean = false

        /** memory | pgvector（pgvector 实现按 classpath 守门，P2） */
        var type: String = "memory"

        var similarityThreshold: Double = 0.0

        var topK: Int = 4
    }

    class MemoryProperties {
        var enabled: Boolean = false

        /** memory | jdbc（jdbc=消费方自给 ChatMemoryRepository Bean 覆盖，框架不装配） */
        var type: String = "memory"

        /** 窗口最大消息条数（MessageWindowChatMemory.maxMessages） */
        var maxMessages: Int = 20
    }
}
