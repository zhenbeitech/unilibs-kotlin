package tech.zhenbei.unilibs.ai.client

import org.springframework.core.io.DefaultResourceLoader
import reactor.core.publisher.Flux
import tech.zhenbei.unilibs.ai.context.AiTokens
import tech.zhenbei.unilibs.ai.guard.AiGuardrail
import tech.zhenbei.unilibs.ai.guard.AiGuardrailViolation
import tech.zhenbei.unilibs.ai.observation.AiCallEmitter
import tech.zhenbei.unilibs.ai.observation.AiCallListener
import tech.zhenbei.unilibs.ai.observation.AiCallRecord
import tech.zhenbei.unilibs.ai.properties.UniAiProperties
import tech.zhenbei.unilibs.common.util.json.JacksonUtils
import tools.jackson.databind.JsonNode
import java.util.concurrent.atomic.AtomicInteger

/**
 * Mock 门面实现——CI/本地无 API key 时的全链路替身。
 *
 * <p>fixed 模式：恒返回 `unilibs.ai.mock.response`。
 * script 模式：脚本 JSON 数组按序匹配——条目可带 `operation`（精确匹配请求 operation）
 * 与 `contains`（任一消息内容包含该子串）条件，两者同时存在则都需命中；无条件条目
 * 作为兜底按序轮转。用法见测试资源 `ai/mock-responses.json`。
 *
 * <p>同样发布 [AiCallRecord]（attempts 恒 1，tokens 用 [AiTokens] 估算），CI 的审计链路
 * 不断流；结构化校验反馈重试与真实实现同一内核（[StructuredOutputSupport]）——script
 * 可用 `contains` 匹配反馈消息来模拟"第二次修正"。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class MockAiChatClient(
    private val props: UniAiProperties.MockProperties,
    private val listeners: List<AiCallListener> = emptyList(),
    private val guardrails: List<AiGuardrail> = emptyList()
) : AiChatClient {

    private val emitter = AiCallEmitter(listeners)

    // mock 脚本与目标类字段不必严格对齐（脚本可携带比目标类更多的演示字段）；
    // chatStructured 会反序列化消费方的任意 targetClass，必须 identity 命名——
    // 故用 CAMEL_CASE_MAPPER（宽松解析 + KotlinModule 已在 common 统一注册），不用 snake 的 DEFAULT_MAPPER
    private val objectMapper = JacksonUtils.CAMEL_CASE_MAPPER
    private val scripts: List<ScriptEntry> by lazy { loadScripts() }
    private val cursor = AtomicInteger(0)

    override fun chat(request: AiChatRequest): AiChatResult {
        guardrails.firstNotNullOfOrNull { it.checkInput(request) }?.let { throw it.toException() }
        val content = respond(request)
        val result = AiChatResult(
            content = content,
            model = "mock-model",
            provider = request.provider ?: "mock",
            usage = AiUsage(
                AiTokens.estimate(request.messages.joinToString("") { it.content }),
                AiTokens.estimate(content)
            ),
            latencyMs = 1
        )
        guardrails.firstNotNullOfOrNull { it.checkOutput(request, result) }?.let { throw it.toException() }
        emit(request, result)
        return result
    }

    override fun stream(request: AiChatRequest): Flux<String> = Flux.just(respond(request))

    override fun <T : Any> chatStructured(request: AiChatRequest, targetClass: Class<T>): T =
        chatStructured(request, targetClass, AiOutputValidator { null })

    override fun <T : Any> chatStructured(
        request: AiChatRequest,
        targetClass: Class<T>,
        validator: AiOutputValidator<T>
    ): T = StructuredOutputSupport.execute(
        request.messages, targetClass, validator,
        chatOnce = { messages -> chat(request.copy(messages = messages)) },
        parse = { objectMapper.readValue(it, targetClass) }
    )

    // ---------- 内部 ----------

    private fun respond(request: AiChatRequest): String {
        if (props.mode.equals("fixed", ignoreCase = true)) {
            return props.response
        }
        val matched = scripts.firstOrNull { it.matches(request) }
            ?: unconditional().let { seq ->
                if (seq.isEmpty()) {
                    throw AiChatException(
                        AiChatException.Code.CONFIG_ERROR,
                        "mock script exhausted: no entry matches operation='${request.operation}' " +
                                "and no unconditional fallback entries exist"
                    )
                }
                seq[cursor.getAndIncrement() % seq.size]
            }
        return matched.response
    }

    private fun unconditional(): List<ScriptEntry> = scripts.filter { it.operation == null && it.contains == null }

    private fun loadScripts(): List<ScriptEntry> {
        // yml 占位符缺省时给的是空串而非 null：getResource("") 会命中 classpath 根上的
        // 第一个条目（如 jar），把二进制当 JSON 解析，报错完全看不出来——必须显式拦下
        val location = props.scriptFile?.takeIf { it.isNotBlank() }
            ?: throw AiChatException(
                AiChatException.Code.CONFIG_ERROR,
                "mock mode=script requires unilibs.ai.mock.script-file"
            )
        return try {
            val resource = DefaultResourceLoader().getResource(location)
            val root: JsonNode = objectMapper.readTree(resource.inputStream)
            // 注意：JsonNode 自带成员 map(Function)（返回单值、成员优先于 stdlib 扩展），
            // 必须走 iterator().asSequence() 才是 Kotlin Iterable.map
            root.iterator().asSequence().map { node ->
                ScriptEntry(
                    operation = node.path("operation").asString(null),
                    contains = node.path("contains").asString(null),
                    response = node.path("response").asString("")
                )
            }.toList()
        } catch (ex: Exception) {
            throw AiChatException(
                AiChatException.Code.CONFIG_ERROR,
                "failed to load mock script '$location': ${ex.message}",
                cause = ex
            )
        }
    }

    private fun emit(request: AiChatRequest, result: AiChatResult) {
        val record = AiCallRecord(
            operation = request.operation,
            provider = result.provider,
            model = result.model,
            success = true,
            errorCode = null,
            promptTokens = result.usage.promptTokens,
            completionTokens = result.usage.completionTokens,
            latencyMs = result.latencyMs,
            attempts = 1,
            promptDigest = AiCallRecord.digestOf(request.messages.firstOrNull()?.content.orEmpty()),
            timestamp = System.currentTimeMillis(),
            context = request.context
        )
        emitter.emit(record)
    }

    private fun AiGuardrailViolation.toException(): AiChatException =
        AiChatException(AiChatException.Code.CONTENT_FILTER, toString())

    private data class ScriptEntry(val operation: String?, val contains: String?, val response: String) {
        fun matches(request: AiChatRequest): Boolean {
            if (operation == null && contains == null) return false
            if (operation != null && operation != request.operation) return false
            if (contains != null && request.messages.none {
                    it.content.contains(
                        contains,
                        ignoreCase = true
                    )
                }) return false
            return true
        }
    }
}
