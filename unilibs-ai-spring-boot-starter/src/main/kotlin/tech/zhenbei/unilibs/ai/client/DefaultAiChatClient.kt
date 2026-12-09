package tech.zhenbei.unilibs.ai.client

import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.SystemMessage
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.converter.BeanOutputConverter
import org.springframework.ai.openai.OpenAiChatModel
import org.springframework.ai.openai.OpenAiChatOptions
import org.springframework.ai.retry.NonTransientAiException
import org.springframework.ai.retry.TransientAiException
import reactor.core.publisher.Flux
import tech.zhenbei.unilibs.ai.guard.AiGuardrail
import tech.zhenbei.unilibs.ai.guard.AiGuardrailViolation
import tech.zhenbei.unilibs.ai.observation.AiCallEmitter
import tech.zhenbei.unilibs.ai.observation.AiCallListener
import tech.zhenbei.unilibs.ai.observation.AiCallRecord
import tech.zhenbei.unilibs.ai.router.AiModelConfig
import tech.zhenbei.unilibs.ai.router.AiModelRouter
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger

/**
 * 门面默认实现：多 provider 路由（operation 路由 §12.5）+ 分类重试 + per-provider 限流
 * （§12.2）+ 结构化输出校验反馈重试（§12.3）+ 调用记录（§12.1）。
 *
 * <p>重试策略（设计 §4.6）：仅可重试错误码（RATE_LIMITED/TIMEOUT/PROVIDER_ERROR）按
 * provider 配置做指数退避；PARSE_FAILED/INVALID_OUTPUT/CONTENT_FILTER/CONFIG_ERROR 首次即抛。
 * SDK 层 HTTP 重试固定为 0（见 [tech.zhenbei.unilibs.ai.provider.AiProviderRegistry]），
 * 保证重试只发生在这一处。限流在每次尝试前 acquire（单发与批量共享同一只令牌桶）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class DefaultAiChatClient(
    private val registry: AiModelRouter,
    private val listeners: List<AiCallListener> = emptyList(),
    private val guardrails: List<AiGuardrail> = emptyList()
) : AiChatClient {

    private val emitter = AiCallEmitter(listeners)

    override fun chat(request: AiChatRequest): AiChatResult {
        // 输入护栏：模型调用前短路（零调用零 token）
        inputViolation(request)?.let { violation ->
            val ex = violation.toException()
            emit(
                request, "unknown", "unknown", success = false, errorCode = ex.code.name,
                promptTokens = 0, completionTokens = 0, attempts = 0, latencyMs = 0
            )
            throw ex
        }
        val call = chatInternal(request)
        // 输出护栏：结果返回前拦截（token 已消耗，记入失败记录）
        call.result?.let { result ->
            outputViolation(request, result)?.let { violation ->
                val ex = violation.toException()
                emit(
                    request, call.provider, call.model, success = false, errorCode = ex.code.name,
                    promptTokens = result.usage.promptTokens, completionTokens = result.usage.completionTokens,
                    attempts = call.attempts, latencyMs = call.latencyMs
                )
                throw ex
            }
        }
        emit(
            request,
            provider = call.provider,
            model = call.model,
            success = call.result != null,
            errorCode = call.failure?.code?.name,
            promptTokens = call.result?.usage?.promptTokens ?: 0,
            completionTokens = call.result?.usage?.completionTokens ?: 0,
            attempts = call.attempts,
            latencyMs = call.latencyMs
        )
        return call.result ?: throw call.failure!!
    }

    override fun stream(request: AiChatRequest): Flux<String> {
        val providerName = registry.resolveNameForOperation(request.provider, request.operation)
        val model = registry.resolve(providerName)
        val prompt = buildPrompt(providerName, request)
        return model.stream(prompt)
            .mapNotNull { it.result?.output?.text }
            .onErrorMap { if (it is AiChatException) it else classify(it, providerName) }
    }

    override fun <T : Any> chatStructured(request: AiChatRequest, targetClass: Class<T>): T =
        structuredInternal(request, targetClass, null)

    override fun <T : Any> chatStructured(
        request: AiChatRequest,
        targetClass: Class<T>,
        validator: AiOutputValidator<T>
    ): T = structuredInternal(request, targetClass, validator)

    private fun <T : Any> structuredInternal(
        request: AiChatRequest,
        targetClass: Class<T>,
        validator: AiOutputValidator<T>?
    ): T {
        // 输入护栏在入口查一次；输出护栏在 chatOnce 内对每次生成拦截（不进反馈重试）
        inputViolation(request)?.let { throw it.toException() }
        val converter = BeanOutputConverter(targetClass)
        val startedAt = System.nanoTime()
        // 聚合口径：一次 chatStructured 只发一条记录，反馈重试的多次生成累进 attempts/tokens
        var attemptsTotal = 0
        var promptTokens = 0
        var completionTokens = 0
        var lastProvider = "unknown"
        var lastModel = "unknown"
        try {
            val value = StructuredOutputSupport.execute(
                request.messages, targetClass, validator,
                chatOnce = { messages ->
                    val req = request.copy(
                        messages = appendFormatInstruction(messages, converter.getFormat()),
                        jsonMode = true
                    )
                    val call = chatInternal(req)
                    attemptsTotal += call.attempts
                    call.result?.let {
                        outputViolation(request, it)?.let { violation -> throw violation.toException() }
                        promptTokens += it.usage.promptTokens
                        completionTokens += it.usage.completionTokens
                        lastProvider = it.provider
                        lastModel = it.model
                    }
                    call.result ?: throw call.failure!!
                },
                parse = { converter.convert(it) }
            )
            emit(
                request, lastProvider, lastModel, success = true, errorCode = null,
                promptTokens = promptTokens, completionTokens = completionTokens,
                attempts = attemptsTotal, latencyMs = sinceMs(startedAt)
            )
            return value
        } catch (ex: AiChatException) {
            emit(
                request, lastProvider, lastModel, success = false, errorCode = ex.code.name,
                promptTokens = promptTokens, completionTokens = completionTokens,
                attempts = attemptsTotal, latencyMs = sinceMs(startedAt)
            )
            throw ex
        }
    }

    // ---------- 内部：单次调用（解析前，不发布记录——发布点统一在公开方法） ----------

    private class InternalCall(
        val result: AiChatResult?,
        val failure: AiChatException?,
        val attempts: Int,
        val latencyMs: Long,
        val provider: String,
        val model: String
    )

    private fun chatInternal(request: AiChatRequest): InternalCall {
        val providerName = registry.resolveNameForOperation(request.provider, request.operation)
        val model = registry.resolve(providerName)
        val config = registry.modelConfig(providerName)
        val limiter = registry.rateLimiterFor(providerName)
        val prompt = buildPrompt(providerName, request)
        val fallbackModel = config?.model ?: request.model ?: "unknown"
        val startedAt = System.nanoTime()
        val attempts = AtomicInteger(0)
        try {
            val response = withRetry(providerName, config, attempts) {
                limiter?.acquire()
                model.call(prompt)
            }
            val text = response.result?.output?.text
                ?: throw AiChatException(AiChatException.Code.PROVIDER_ERROR, "empty response content", providerName)
            val usage = response.metadata.usage
            // metadata.model 按 API 声明非空，但部分 OpenAI 兼容网关会缺省——显式可空化兜底
            val rawModel: String? = response.metadata.model
            val result = AiChatResult(
                content = text,
                model = rawModel ?: fallbackModel,
                provider = providerName,
                usage = AiUsage(usage.promptTokens, usage.completionTokens),
                latencyMs = sinceMs(startedAt)
            )
            return InternalCall(result, null, attempts.get(), sinceMs(startedAt), providerName, result.model)
        } catch (ex: AiChatException) {
            return InternalCall(null, ex, attempts.get(), sinceMs(startedAt), providerName, fallbackModel)
        }
    }

    // ---------- 内部：prompt 组装 ----------

    private fun buildPrompt(providerName: String, request: AiChatRequest): Prompt {
        val messages = request.messages.map { m ->
            when (m.role) {
                AiMessage.ROLE_SYSTEM -> SystemMessage(m.content)
                AiMessage.ROLE_USER -> UserMessage(m.content)
                AiMessage.ROLE_ASSISTANT -> AssistantMessage(m.content)
                else -> throw AiChatException(
                    AiChatException.Code.CONFIG_ERROR, "unknown message role '${m.role}'", providerName
                )
            }
        }
        // 仅设置请求级覆盖项；null 项留给 provider 默认值（Spring AI 运行时 options 与
        // 模型 defaultOptions 按"非空覆盖"合并）
        val options = OpenAiChatOptions.builder()
        request.model?.let { options.model(it) }
        request.temperature?.let { options.temperature(it) }
        request.maxTokens?.let { options.maxTokens(it) }
        request.topP?.let { options.topP(it) }
        if (request.jsonMode) {
            val responseFormat = OpenAiChatModel.ResponseFormat()
            responseFormat.type = OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT
            options.responseFormat(responseFormat)
        }
        return Prompt(messages, options.build())
    }

    private fun appendFormatInstruction(messages: List<AiMessage>, format: String): List<AiMessage> {
        val last = messages.last()
        return if (last.role == AiMessage.ROLE_USER) {
            messages.dropLast(1) + last.copy(content = last.content + "\n\n" + format)
        } else {
            messages + AiMessage.user(format)
        }
    }

    // ---------- 内部：分类重试 ----------

    private fun <T> withRetry(
        providerName: String,
        config: AiModelConfig?,
        attempts: AtomicInteger,
        block: () -> T
    ): T {
        val maxAttempts = config?.retryMaxAttempts ?: DEFAULT_MAX_ATTEMPTS
        val backoffInitialMs = config?.retryBackoffInitialMs ?: DEFAULT_BACKOFF_MS
        var delayMs = backoffInitialMs
        while (true) {
            attempts.incrementAndGet()
            try {
                return block()
            } catch (ex: AiChatException) {
                if (!ex.retryable || attempts.get() >= maxAttempts) throw ex
            } catch (ex: Exception) {
                val mapped = classify(ex, providerName)
                if (!mapped.retryable || attempts.get() >= maxAttempts) throw mapped
            }
            try {
                Thread.sleep(delayMs)
            } catch (ex: InterruptedException) {
                Thread.currentThread().interrupt()
                throw AiChatException(AiChatException.Code.TIMEOUT, "retry interrupted", providerName, ex)
            }
            delayMs *= 2
        }
    }

    /** 底层异常 → 门面异常分类（沿因果链匹配；无法识别归 PROVIDER_ERROR，属可重试类） */
    private fun classify(cause: Throwable, providerName: String): AiChatException {
        val chain = generateSequence(cause) { it.cause }
        return when {
            chain.any { it is TransientAiException } ->
                AiChatException(
                    AiChatException.Code.RATE_LIMITED,
                    cause.message ?: "transient provider error",
                    providerName,
                    cause
                )

            chain.any { it is NonTransientAiException } ->
                // TransientAiException 是 NonTransient 的子类，必须先于本分支匹配。
                // 4xx 类确定失败：码归 PROVIDER_ERROR 便于消费方统一处理，但打不可重试标记。
                AiChatException(
                    AiChatException.Code.PROVIDER_ERROR,
                    cause.message ?: "non-transient provider error",
                    providerName,
                    cause,
                    retryableOverride = false
                )

            chain.any { it is IOException || it is TimeoutException } ->
                AiChatException(AiChatException.Code.TIMEOUT, cause.message ?: "io timeout", providerName, cause)

            chain.any { it.javaClass.simpleName.contains("RateLimit", ignoreCase = true) } ->
                AiChatException(AiChatException.Code.RATE_LIMITED, cause.message ?: "rate limited", providerName, cause)

            else ->
                AiChatException(
                    AiChatException.Code.PROVIDER_ERROR,
                    cause.message ?: "provider error",
                    providerName,
                    cause
                )
        }
    }

    // ---------- 内部：护栏（§5.1） ----------

    private fun inputViolation(request: AiChatRequest): AiGuardrailViolation? =
        guardrails.firstNotNullOfOrNull { it.checkInput(request) }

    private fun outputViolation(request: AiChatRequest, result: AiChatResult): AiGuardrailViolation? =
        guardrails.firstNotNullOfOrNull { it.checkOutput(request, result) }

    private fun AiGuardrailViolation.toException(): AiChatException =
        AiChatException(AiChatException.Code.CONTENT_FILTER, toString())

    // ---------- 内部：调用记录（§12.1） ----------

    private fun emit(
        request: AiChatRequest,
        provider: String,
        model: String,
        success: Boolean,
        errorCode: String?,
        promptTokens: Int,
        completionTokens: Int,
        attempts: Int,
        latencyMs: Long
    ) {
        if (listeners.isEmpty()) return
        val record = AiCallRecord(
            operation = request.operation,
            provider = provider,
            model = model,
            success = success,
            errorCode = errorCode,
            promptTokens = promptTokens,
            completionTokens = completionTokens,
            latencyMs = latencyMs,
            attempts = attempts,
            promptDigest = AiCallRecord.digestOf(request.messages.firstOrNull()?.content.orEmpty()),
            timestamp = System.currentTimeMillis(),
            context = request.context
        )
        emitter.emit(record)
    }

    private fun sinceMs(startedAt: Long): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)

    private companion object {
        const val DEFAULT_MAX_ATTEMPTS = 2
        const val DEFAULT_BACKOFF_MS = 500L
    }
}
