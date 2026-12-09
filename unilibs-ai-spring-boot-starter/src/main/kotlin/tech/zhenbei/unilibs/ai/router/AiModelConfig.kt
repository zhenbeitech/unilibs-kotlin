package tech.zhenbei.unilibs.ai.router

/**
 * 模型配置快照（设计 §13.1）——router 的值对象，data class 等值比较是"模型实例复用"的依据：
 * 刷新时配置未变的 provider 不重建 ChatModel。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
data class AiModelConfigs(
    /** 全部 provider 配置（含 enabled=false 的行——排除发生在 registry 侧） */
    val providers: Map<String, AiModelConfig>,

    /** 默认 provider 名；null=未设置（providers 非空时校验必填） */
    val defaultProvider: String?,

    /** operation → provider 路由表（优先级：显式 provider > 本表 > default） */
    val routing: Map<String, String>
)

/**
 * 单个 provider 的连接与默认参数（与 yml 的 `unilibs.ai.providers.<name>` 一一对应）。
 */
data class AiModelConfig(
    val name: String,

    /** true=参与路由；false=软下线（registry 侧整体排除，不删行） */
    val enabled: Boolean = true,

    /** OpenAI 兼容服务根地址 */
    val baseUrl: String = "https://api.openai.com",

    /** API key。yml 源走环境变量注入；DB 源由消费方负责列安全（建议列加密/网络隔离） */
    val apiKey: String = "",

    /** 完整 chat 路径，须以 `/chat/completions` 结尾，前缀并入 base-url */
    val chatPath: String = "/v1/chat/completions",

    /** 默认 chat 模型名 */
    val model: String = "gpt-4o-mini",

    /** Embedding 模型名；null=该 provider 不提供 embedding */
    val embeddingModel: String? = null,

    val temperature: Double? = null,

    val maxTokens: Int? = null,

    /** 单次调用超时（毫秒） */
    val timeoutMs: Long = 30_000,

    /** 重试（仅可重试错误码，指数退避） */
    val retryMaxAttempts: Int = 2,

    val retryBackoffInitialMs: Long = 500,

    /** 每分钟最大请求数；0/null=不限流 */
    val rateLimitRpm: Long = 0
)
