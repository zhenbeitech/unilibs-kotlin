package tech.zhenbei.unilibs.ai.client

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * AiChatRequest 构造器/工厂兼容性契约。Java 消费方以 8 个位置参数调用构造器：
 * `(messages, operation, provider, model, temperature, maxTokens, jsonMode, context)`。
 * `topP` 只能追加在参数列表末尾——前插会错位破坏既有调用（见 AiChatRequest KDoc）。
 */
class AiChatRequestTest {

    private val messages = listOf(AiMessage.user("q"))

    @Test
    fun `8 positional args keep java caller contract with topP defaulted to null`() {
        val request = AiChatRequest(
            messages, "unit-test", "fake", "model-x", 0.7, 256, false,
            mapOf("enterpriseId" to "9527")
        )

        assertEquals(messages, request.messages)
        assertEquals("unit-test", request.operation)
        assertEquals("fake", request.provider)
        assertEquals("model-x", request.model)
        assertEquals(0.7, request.temperature)
        assertEquals(256, request.maxTokens)
        assertEquals(false, request.jsonMode)
        assertEquals(mapOf("enterpriseId" to "9527"), request.context)
        assertNull(request.topP)
    }

    @Test
    fun `trailing topP positional arg carries sampling override`() {
        val request = AiChatRequest(
            messages, "unit-test", "fake", "model-x", 0.7, 256, false,
            emptyMap(), 0.9
        )

        assertEquals(0.9, request.topP)
        assertEquals(emptyMap<String, String>(), request.context)
    }

    @Test
    fun `of factory full overload accepts context and topP`() {
        val request = AiChatRequest.of(messages, "unit-test", "fake", "model-x", 0.7, 256, false, emptyMap(), 0.9)

        assertEquals(0.9, request.topP)
        assertEquals(emptyMap<String, String>(), request.context)
    }

    @Test
    fun `minimal of factory defaults context and topP`() {
        val request = AiChatRequest.of(messages, "unit-test")

        assertNull(request.topP)
        assertEquals(emptyMap<String, String>(), request.context)
    }

    @Test
    fun `copy with named args keeps topP overridable`() {
        val request = AiChatRequest(messages, "unit-test", null, null, null, null, false, emptyMap(), 0.9)

        val copied = request.copy(jsonMode = true)

        assertEquals(0.9, copied.topP)
        assertEquals(true, copied.jsonMode)
    }
}
