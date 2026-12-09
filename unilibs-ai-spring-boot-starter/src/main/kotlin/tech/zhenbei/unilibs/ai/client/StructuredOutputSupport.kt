package tech.zhenbei.unilibs.ai.client

/**
 * 结构化输出执行内核（P1，设计 §12.3）——[DefaultAiChatClient] 与 [MockAiChatClient] 共用：
 * 解析（失败 PARSE_FAILED 即抛，语义不变）→ 校验（[AiOutputValidator]）→ 违规则带反馈
 * 重新生成一次 → 仍违规抛 INVALID_OUTPUT。validator 为 null 时退化为单次"解析即返回"。
 *
 * <p>生成尝试上限 2 硬编码：更多次反馈仍失败说明 prompt/约束本身有问题，继续重试只是烧 token。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
internal object StructuredOutputSupport {

    const val MAX_GENERATION_ATTEMPTS = 2

    /**
     * @param originalMessages 原始消息（实现方负责按需注入 format 指令与 jsonMode）
     * @param chatOnce         单次生成（messages → 结果）；内部异常直接上抛（不属解析/校验范畴）
     * @param parse            原始文本 → 目标类型；抛出即 PARSE_FAILED
     */
    fun <T : Any> execute(
        originalMessages: List<AiMessage>,
        targetClass: Class<T>,
        validator: AiOutputValidator<T>?,
        chatOnce: (List<AiMessage>) -> AiChatResult,
        parse: (String) -> T
    ): T {
        var messages = originalMessages
        var lastViolation: String = ""
        var lastRaw: String = ""
        var lastProvider: String? = null

        repeat(MAX_GENERATION_ATTEMPTS) { attempt ->
            val result = chatOnce(messages)
            lastProvider = result.provider
            lastRaw = result.content
            val value = try {
                parse(result.content)
            } catch (ex: Exception) {
                throw AiChatException(
                    AiChatException.Code.PARSE_FAILED,
                    "structured output parse failed for ${targetClass.simpleName}: ${ex.message}",
                    result.provider,
                    ex
                )
            }
            val violation = validator?.validate(value)
            if (violation == null) return value
            lastViolation = violation
            if (attempt < MAX_GENERATION_ATTEMPTS - 1) {
                messages = messages +
                        AiMessage.assistant(result.content) +
                        AiMessage.user(
                            "上一次输出违反约束：$violation\n" +
                                    "请严格修正后重新输出，仍然只输出符合此前格式要求的 JSON，不要输出任何其他内容。"
                        )
            }
        }
        throw AiChatException(
            AiChatException.Code.INVALID_OUTPUT,
            "structured output for ${targetClass.simpleName} failed validation after " +
                    "$MAX_GENERATION_ATTEMPTS attempts: $lastViolation; last output: ${lastRaw.take(200)}",
            lastProvider
        )
    }
}
