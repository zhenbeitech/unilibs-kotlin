package tech.zhenbei.unilibs.ai.client

import reactor.core.publisher.Flux

/**
 * AI 调用门面——本 starter 对消费方暴露的唯一稳定契约。
 *
 * <p>设计要点：
 * <ul>
 *   <li>Java 消费方友好：实现类为 Kotlin，但公共签名无默认参数（重载/工厂承担）、
 *       不暴露 Spring AI / OpenAI SDK 类型——Spring AI 的 API 变动被挡在框架内部；</li>
 *   <li>可观测：实现方应按实现文档发布 AiCallRecord 事件（P1）并记录 Micrometer 指标；</li>
 *   <li>弹性：可重试错误码（RATE_LIMITED/TIMEOUT/PROVIDER_ERROR）由实现按 provider
 *       配置完成分类重试，抛出即额度耗尽。</li>
 * </ul>
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
interface AiChatClient {

    /**
     * 同步调用。请求中的 provider 为空时路由到默认 provider。
     *
     * @throws AiChatException 分类见 [AiChatException.Code]
     */
    fun chat(request: AiChatRequest): AiChatResult

    /**
     * 流式调用（v1 消费方可用不到；非响应式应用忽略本入口）。
     */
    fun stream(request: AiChatRequest): Flux<String>

    /**
     * 结构化输出：由 targetClass 推导 JSON schema 指令注入 prompt，解析模型返回为对象。
     *
     * @throws AiChatException code=PARSE_FAILED 表示模型返回无法解析为 targetClass——
     *         消费方"宁转勿编"兜底依赖此语义（不重试，避免重复生成烧 token）
     */
    fun <T : Any> chatStructured(request: AiChatRequest, targetClass: Class<T>): T

    /**
     * 结构化输出 + 语义约束校验（P1，设计 §12.3）：解析成功但 validator 违规时，携带违规
     * 描述反馈模型重新生成一次；仍违规抛 INVALID_OUTPUT。closed-vocab 打标等场景的数据质量闸门。
     */
    fun <T : Any> chatStructured(
        request: AiChatRequest,
        targetClass: Class<T>,
        validator: AiOutputValidator<T>
    ): T
}
