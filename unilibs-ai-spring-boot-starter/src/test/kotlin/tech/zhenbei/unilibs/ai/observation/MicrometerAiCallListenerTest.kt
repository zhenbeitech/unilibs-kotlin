package tech.zhenbei.unilibs.ai.observation

import io.micrometer.core.instrument.simple.SimpleMeterRegistry

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MicrometerAiCallListenerTest {

    private fun record(success: Boolean, promptTokens: Int = 10, completionTokens: Int = 5) = AiCallRecord(
        operation = "kefu-reply",
        provider = "zhipu",
        model = "glm-4-flash",
        success = success,
        errorCode = if (success) null else "RATE_LIMITED",
        promptTokens = promptTokens,
        completionTokens = completionTokens,
        latencyMs = 120,
        attempts = 2,
        promptDigest = AiCallRecord.digestOf("客户提问"),
        timestamp = 1_700_000_000_000
    )

    @Test
    fun `records timer and token counters with tags`() {
        val registry = SimpleMeterRegistry()
        val listener = MicrometerAiCallListener(registry)

        listener.onCall(record(success = true))
        listener.onCall(record(success = false))

        assertEquals(2, registry.find("unilibs.ai.call").timers().size) // succeeded + failed 两个 tag 组合
        assertEquals(
            1,
            registry.find("unilibs.ai.call").tag("outcome", "succeeded").timers().size
        )
        assertEquals(20.0, registry.find("unilibs.ai.tokens.prompt").tag("provider", "zhipu").counter()?.count())
        assertEquals(10.0, registry.find("unilibs.ai.tokens.completion").counter()?.count())
    }
}
