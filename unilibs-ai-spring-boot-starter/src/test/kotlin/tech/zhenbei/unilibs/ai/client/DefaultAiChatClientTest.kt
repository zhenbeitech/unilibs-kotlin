package tech.zhenbei.unilibs.ai.client

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.metadata.ChatResponseMetadata
import org.springframework.ai.chat.metadata.DefaultUsage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.ChatOptions
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.openai.OpenAiChatOptions
import org.springframework.ai.retry.NonTransientAiException
import org.springframework.ai.retry.TransientAiException
import reactor.core.publisher.Flux
import tech.zhenbei.unilibs.ai.guard.AiGuardrail
import tech.zhenbei.unilibs.ai.guard.AiGuardrailLane
import tech.zhenbei.unilibs.ai.guard.AiGuardrailViolation
import tech.zhenbei.unilibs.ai.observation.AiCallListener
import tech.zhenbei.unilibs.ai.observation.AiCallRecord
import tech.zhenbei.unilibs.ai.router.AiModelConfig
import tech.zhenbei.unilibs.ai.router.AiModelRouter

/** 结构化输出测试靶（Jackson 友好：无参构造 + 可变字段） */
class SampleReply {
    var reply: String? = null
}

class DefaultAiChatClientTest {

    // ---------- 测试替身 ----------

    private class FakeModel(private val responder: () -> ChatResponse) : ChatModel {
        var calls = 0
            private set
        var lastPrompt: Prompt? = null
            private set

        override fun call(prompt: Prompt): ChatResponse {
            calls++
            lastPrompt = prompt
            return responder()
        }

        override fun stream(prompt: Prompt): Flux<ChatResponse> =
            Flux.error(UnsupportedOperationException("stream not needed in unit test"))
    }

    private class FakeRouter(
        private val model: ChatModel,
        private val config: AiModelConfig? = null
    ) : AiModelRouter {
        override fun resolveName(provider: String?): String = "fake"
        override fun resolve(provider: String?): ChatModel = model
        override fun modelConfig(provider: String?): AiModelConfig? = config
    }

    private fun chatResponse(text: String, promptTokens: Int = 10, completionTokens: Int = 5) =
        ChatResponse.builder()
            .generations(listOf(Generation(AssistantMessage(text))))
            .metadata(
                ChatResponseMetadata.builder()
                    .id("test")
                    .model("fake-model")
                    .usage(DefaultUsage(promptTokens, completionTokens))
                    .build()
            )
            .build()

    private fun retryProps(maxAttempts: Int, backoffMs: Long = 1) = AiModelConfig(
        name = "fake",
        apiKey = "test-key",
        retryMaxAttempts = maxAttempts,
        retryBackoffInitialMs = backoffMs
    )

    // ---------- chat ----------

    @Test
    fun `chat maps result content usage provider and latency`() {
        val model = FakeModel { chatResponse("你好", 11, 7) }
        val client = DefaultAiChatClient(FakeRouter(model))

        val result = client.chat(
            AiChatRequest.of(listOf(AiMessage.system("s"), AiMessage.user("hi")), "unit-test")
        )

        assertEquals("你好", result.content)
        assertEquals("fake-model", result.model)
        assertEquals("fake", result.provider)
        assertEquals(11, result.usage.promptTokens)
        assertEquals(7, result.usage.completionTokens)
        assertEquals(18, result.usage.totalTokens)
        assertTrue(result.latencyMs >= 0)
    }

    @Test
    fun `chat maps message roles and per-request overrides into prompt options`() {
        val model = FakeModel { chatResponse("ok") }
        val client = DefaultAiChatClient(FakeRouter(model))

        client.chat(
            AiChatRequest.of(
                listOf(AiMessage.system("sys"), AiMessage.user("q"), AiMessage.assistant("a"), AiMessage.user("q2")),
                "unit-test",
                "fake",
                "model-x",
                0.5,
                256,
                false,
                emptyMap(),
                0.9
            )
        )

        val prompt = model.lastPrompt!!
        assertEquals(4, prompt.instructions.size)
        val options = assertInstanceOf(OpenAiChatOptions::class.java, prompt.options as ChatOptions)
        assertEquals("model-x", options.model)
        assertEquals(0.5, options.temperature!!)
        assertEquals(256, options.maxTokens)
        assertEquals(0.9, options.topP!!)
        assertTrue(options.responseFormat == null)
    }

    @Test
    fun `topP absent in request leaves provider default in prompt options`() {
        val model = FakeModel { chatResponse("ok") }
        val client = DefaultAiChatClient(FakeRouter(model))

        client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "unit-test"))

        val options = model.lastPrompt!!.options as OpenAiChatOptions
        assertEquals(null, options.topP)
    }

    @Test
    fun `jsonMode sets JSON_OBJECT response format`() {
        val model = FakeModel { chatResponse("{}") }
        val client = DefaultAiChatClient(FakeRouter(model))

        client.chat(
            AiChatRequest.of(listOf(AiMessage.user("q")), "unit-test")
                .let { AiChatRequest(it.messages, it.operation, null, null, null, null, true) }
        )

        val options = model.lastPrompt!!.options as OpenAiChatOptions
        assertEquals(
            org.springframework.ai.openai.OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT,
            options.responseFormat?.type
        )
    }

    // ---------- 分类重试 ----------

    @Test
    fun `retryable error is retried until success`() {
        var attempted = 0
        val model = FakeModel {
            attempted++
            if (attempted < 3) throw TransientAiException("temporarily unavailable")
            chatResponse("recovered")
        }
        val client = DefaultAiChatClient(FakeRouter(model, retryProps(maxAttempts = 3)))

        val result = client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "retry-test"))
        assertEquals("recovered", result.content)
        assertEquals(3, attempted)
    }

    @Test
    fun `retryable error exhausts attempts and surfaces RATE_LIMITED`() {
        var attempted = 0
        val model = FakeModel {
            attempted++
            throw TransientAiException("rate limited")
        }
        val client = DefaultAiChatClient(FakeRouter(model, retryProps(maxAttempts = 2)))

        val ex = assertThrows(AiChatException::class.java) {
            client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "retry-test"))
        }
        assertEquals(AiChatException.Code.RATE_LIMITED, ex.code)
        assertEquals(2, attempted)
    }

    @Test
    fun `non-retryable provider error is thrown immediately without retry`() {
        var attempted = 0
        val model = FakeModel {
            attempted++
            throw NonTransientAiException("bad request")
        }
        val client = DefaultAiChatClient(FakeRouter(model, retryProps(maxAttempts = 3)))

        val ex = assertThrows(AiChatException::class.java) {
            client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "retry-test"))
        }
        assertEquals(AiChatException.Code.PROVIDER_ERROR, ex.code)
        assertEquals(1, attempted)
    }

    @Test
    fun `io exception classified as TIMEOUT and retried`() {
        var attempted = 0
        val model = FakeModel {
            attempted++
            if (attempted < 2) throw java.io.IOException("connection reset")
            chatResponse("ok")
        }
        val client = DefaultAiChatClient(FakeRouter(model, retryProps(maxAttempts = 2)))

        assertEquals("ok", client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "retry-test")).content)
        assertEquals(2, attempted)
    }

    // ---------- 结构化输出 ----------

    @Test
    fun `chatStructured parses json and injects format instruction into last user message`() {
        val model = FakeModel { chatResponse("""{"reply":"好的"}""") }
        val client = DefaultAiChatClient(FakeRouter(model))

        val parsed =
            client.chatStructured(AiChatRequest.of(listOf(AiMessage.user("q")), "struct-test"), SampleReply::class.java)

        assertEquals("好的", parsed.reply)
        val prompt = model.lastPrompt!!
        val options = prompt.options as OpenAiChatOptions
        assertTrue(options.responseFormat?.type == org.springframework.ai.openai.OpenAiChatModel.ResponseFormat.Type.JSON_OBJECT)
        val lastUser = prompt.instructions.last()
        assertTrue(lastUser.text.orEmpty().contains("json", ignoreCase = true))
    }

    @Test
    fun `chatStructured parse failure throws PARSE_FAILED without retry`() {
        var attempted = 0
        val model = FakeModel {
            attempted++
            chatResponse("这不是 JSON")
        }
        val client = DefaultAiChatClient(FakeRouter(model, retryProps(maxAttempts = 3)))

        val ex = assertThrows(AiChatException::class.java) {
            client.chatStructured(AiChatRequest.of(listOf(AiMessage.user("q")), "struct-test"), SampleReply::class.java)
        }
        assertEquals(AiChatException.Code.PARSE_FAILED, ex.code)
        assertEquals(1, attempted)
    }

    // ---------- P1：观测记录（§12.1） ----------

    private class RecordingListener : AiCallListener {
        val records = mutableListOf<AiCallRecord>()
        override fun onCall(record: AiCallRecord) {
            records.add(record)
        }
    }

    @Test
    fun `chat emits single success record with attempts and usage`() {
        val model = FakeModel { chatResponse("你好", 11, 7) }
        val listener = RecordingListener()
        val client = DefaultAiChatClient(FakeRouter(model), listOf(listener))

        client.chat(AiChatRequest.of(listOf(AiMessage.user("hi"), AiMessage.user("second")), "obs-test"))

        assertEquals(1, listener.records.size)
        val record = listener.records.first()
        assertTrue(record.success)
        assertEquals("obs-test", record.operation)
        assertEquals("fake", record.provider)
        assertEquals("fake-model", record.model)
        assertEquals(11, record.promptTokens)
        assertEquals(7, record.completionTokens)
        assertEquals(1, record.attempts)
        assertEquals(null, record.errorCode)
        assertTrue(record.promptDigest.startsWith("hi"))
        assertTrue(record.promptDigest.contains("len=", ignoreCase = true))
    }

    @Test
    fun `chat emits failure record with exhausted attempts and listener exception is swallowed`() {
        var attempted = 0
        val model = FakeModel {
            attempted++
            throw TransientAiException("rate limited")
        }
        val listener = RecordingListener()
        val failingListener = AiCallListener { throw IllegalStateException("listener bug") }
        val client =
            DefaultAiChatClient(FakeRouter(model, retryProps(maxAttempts = 2)), listOf(listener, failingListener))

        assertThrows(AiChatException::class.java) {
            client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "obs-test"))
        }

        assertEquals(1, listener.records.size)
        val record = listener.records.first()
        assertEquals(false, record.success)
        assertEquals(AiChatException.Code.RATE_LIMITED.name, record.errorCode)
        assertEquals(2, record.attempts)
        assertEquals(0, record.promptTokens)
        assertEquals(0, record.completionTokens)
    }

    // ---------- 调用上下文透传（§14） ----------

    @Test
    fun `request context propagates verbatim into success record`() {
        val model = FakeModel { chatResponse("ok") }
        val listener = RecordingListener()
        val client = DefaultAiChatClient(FakeRouter(model), listOf(listener))

        client.chat(
            AiChatRequest.of(
                listOf(AiMessage.user("q")), "ctx-test",
                mapOf("enterpriseId" to "9527", "userId" to "u-1")
            )
        )

        assertEquals(mapOf("enterpriseId" to "9527", "userId" to "u-1"), listener.records.first().context)
    }

    @Test
    fun `guardrail failure record carries request context and model sees none of it`() {
        val model = FakeModel { chatResponse("不该出现") }
        val listener = RecordingListener()
        val client = DefaultAiChatClient(FakeRouter(model), listOf(listener), listOf(inputGuardrail("禁词")))

        assertThrows(AiChatException::class.java) {
            client.chat(
                AiChatRequest.of(listOf(AiMessage.user("含禁词")), "ctx-test", mapOf("enterpriseId" to "9527"))
            )
        }

        assertEquals(mapOf("enterpriseId" to "9527"), listener.records.first().context)
        // 上下文只进记录，不进 prompt（模型侧不可见）
        assertTrue(model.lastPrompt == null)
    }

    // ---------- P1：结构化校验反馈重试（§12.3） ----------

    @Test
    fun `validator violation triggers feedback retry and succeeds`() {
        var call = 0
        val model = FakeModel {
            call++
            chatResponse(if (call == 1) """{"reply":"坏话"}""" else """{"reply":"好话"}""")
        }
        val listener = RecordingListener()
        val client = DefaultAiChatClient(FakeRouter(model), listOf(listener))

        val parsed = client.chatStructured(
            AiChatRequest.of(listOf(AiMessage.user("q")), "struct-validate"),
            SampleReply::class.java,
            AiOutputValidator { if (it.reply == "坏话") "reply 含违规词" else null }
        )

        assertEquals("好话", parsed.reply)
        assertEquals(2, model.calls)
        // 第二次生成的消息结构：原 user（带 format 指令）+ assistant（首次原始输出）+ user（反馈）
        val instructions = model.lastPrompt!!.instructions
        assertEquals(3, instructions.size)
        assertEquals("""{"reply":"坏话"}""", instructions[1].text)
        assertTrue(instructions[2].text.orEmpty().contains("违反约束"))
        assertTrue(instructions[2].text.orEmpty().contains("reply 含违规词"))
        // 聚合口径：一次 chatStructured 恰好一条记录，attempts/tokens 累计两次生成
        assertEquals(1, listener.records.size)
        val record = listener.records.first()
        assertTrue(record.success)
        assertEquals(2, record.attempts)
        assertEquals(20, record.promptTokens)
        assertEquals(10, record.completionTokens)
    }

    @Test
    fun `validator exhaustion throws INVALID_OUTPUT after two generations`() {
        val model = FakeModel { chatResponse("""{"reply":"坏话"}""") }
        val client = DefaultAiChatClient(FakeRouter(model))

        val ex = assertThrows(AiChatException::class.java) {
            client.chatStructured(
                AiChatRequest.of(listOf(AiMessage.user("q")), "struct-validate"),
                SampleReply::class.java,
                AiOutputValidator { "永远违规" }
            )
        }
        assertEquals(AiChatException.Code.INVALID_OUTPUT, ex.code)
        assertEquals(2, model.calls)
        assertTrue(ex.message.orEmpty().contains("永远违规"))
    }

    // ---------- P1：operation 路由（§12.5） ----------

    @Test
    fun `provider resolves by operation when request provider is absent`() {
        val model = FakeModel { chatResponse("ok") }
        val router = object : AiModelRouter by FakeRouter(model) {
            override fun resolveNameForOperation(provider: String?, operation: String?): String =
                provider ?: if (operation == "kefu-reply") "vip-provider" else "fake"
        }
        val client = DefaultAiChatClient(router)

        val routed = client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "kefu-reply"))
        val defaulted = client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "other-op"))

        assertEquals("vip-provider", routed.provider)
        assertEquals("fake", defaulted.provider)
    }

    // ---------- P2：护栏（§5.1） ----------

    private fun violation(rule: String, lane: AiGuardrailLane) =
        AiGuardrailViolation(lane, rule, "测试违规 $rule")

    private fun inputGuardrail(keyword: String) = object : AiGuardrail {
        override fun checkInput(request: AiChatRequest): AiGuardrailViolation? =
            if (request.messages.any { it.content.contains(keyword) }) violation(
                "banned-word",
                AiGuardrailLane.INPUT
            ) else null
    }

    private fun outputGuardrail(keyword: String) = object : AiGuardrail {
        override fun checkOutput(request: AiChatRequest, result: AiChatResult): AiGuardrailViolation? =
            if (result.content.contains(keyword)) violation("output-filter", AiGuardrailLane.OUTPUT) else null
    }

    @Test
    fun `input guardrail blocks before model call with zero tokens`() {
        val model = FakeModel { chatResponse("不该出现") }
        val listener = RecordingListener()
        val client = DefaultAiChatClient(FakeRouter(model), listOf(listener), listOf(inputGuardrail("禁词")))

        val ex = assertThrows(AiChatException::class.java) {
            client.chat(AiChatRequest.of(listOf(AiMessage.user("这句话包含禁词")), "guard-test"))
        }

        assertEquals(AiChatException.Code.CONTENT_FILTER, ex.code)
        assertTrue(ex.message.orEmpty().contains("banned-word"))
        assertEquals(0, model.calls) // 模型零调用
        assertEquals(1, listener.records.size)
        val record = listener.records.first()
        assertEquals(false, record.success)
        assertEquals(AiChatException.Code.CONTENT_FILTER.name, record.errorCode)
        assertEquals(0, record.promptTokens)
        assertEquals(0, record.attempts)
    }

    @Test
    fun `output guardrail intercepts result and reports consumed tokens`() {
        val model = FakeModel { chatResponse("包含敏感内容的回复", 30, 12) }
        val listener = RecordingListener()
        val client = DefaultAiChatClient(FakeRouter(model), listOf(listener), listOf(outputGuardrail("敏感内容")))

        val ex = assertThrows(AiChatException::class.java) {
            client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "guard-test"))
        }

        assertEquals(AiChatException.Code.CONTENT_FILTER, ex.code)
        assertEquals(1, model.calls) // 模型已调用（token 已消耗）
        val record = listener.records.first()
        assertEquals(false, record.success)
        assertEquals(30, record.promptTokens) // 失败记录带上已消耗用量
        assertEquals(1, record.attempts)
    }

    @Test
    fun `structured output guardrail violation does not enter feedback retry`() {
        val model = FakeModel { chatResponse("""{"reply":"违规回复"}""") }
        val client = DefaultAiChatClient(FakeRouter(model), emptyList(), listOf(outputGuardrail("违规")))

        val ex = assertThrows(AiChatException::class.java) {
            client.chatStructured(
                AiChatRequest.of(listOf(AiMessage.user("q")), "guard-struct"),
                SampleReply::class.java,
                AiOutputValidator { null }
            )
        }
        assertEquals(AiChatException.Code.CONTENT_FILTER, ex.code)
        assertEquals(1, model.calls) // 护栏拦截不触发第二次生成
    }
}
