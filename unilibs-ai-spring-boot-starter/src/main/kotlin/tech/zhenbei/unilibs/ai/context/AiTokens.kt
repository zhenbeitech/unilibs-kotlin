package tech.zhenbei.unilibs.ai.context

import tech.zhenbei.unilibs.ai.client.AiMessage

/**
 * token 数估算（设计 §12.4）。
 *
 * <p>启发式 `chars / 4`（中英混合近似），**不引 tokenizer 依赖**：预算裁剪是保守近似场景，
 * 宁可低估成本高估预算也不值得为此增加依赖；真正的 provider 侧超限错误由门面重试分类兜底。
 * 框架内部（[AiHistoryTrimmer]、mock 用量估算）与消费方共用同一口径。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
object AiTokens {

    /** 单段文本 token 估算（至少 1，空文本 0） */
    @JvmStatic
    fun estimate(text: String): Int =
        if (text.isEmpty()) 0 else (text.length + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN

    /** 单条消息 token 估算（仅内容，不含 role 元数据开销） */
    @JvmStatic
    fun estimate(message: AiMessage): Int = estimate(message.content)

    /** 多条消息合计 token 估算 */
    @JvmStatic
    fun estimate(messages: List<AiMessage>): Int =
        messages.sumOf { estimate(it.content) }

    private const val CHARS_PER_TOKEN = 4
}
