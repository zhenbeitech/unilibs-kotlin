package tech.zhenbei.unilibs.ai.client

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

import tech.zhenbei.unilibs.ai.properties.UniAiProperties

/** 结构化输出测试靶（Jackson 友好：无参构造 + 可变字段） */
class MockReply {
    var reply: String? = null
}

class MockAiChatClientTest {

    private fun fixedProps(response: String = "固定回复") =
        UniAiProperties.MockProperties().apply {
            enabled = true
            mode = "fixed"
            this.response = response
        }

    private fun scriptProps(scriptFile: String) =
        UniAiProperties.MockProperties().apply {
            enabled = true
            mode = "script"
            this.scriptFile = scriptFile
        }

    @Test
    fun `fixed mode always returns configured response`() {
        val client = MockAiChatClient(fixedProps())
        val result = client.chat(AiChatRequest.of(listOf(AiMessage.user("任何问题")), "op"))
        assertEquals("固定回复", result.content)
        assertEquals("mock-model", result.model)
    }

    @Test
    fun `script mode matches by operation`() {
        val client = MockAiChatClient(scriptProps("classpath:ai/mock-responses.json"))
        val result = client.chat(
            AiChatRequest.of(listOf(AiMessage.user("不包含关键词的消息")), "example-structured")
        )
        assertEquals("""{"reply":"你好，我是 mock 客服","handoffRequired":false}""", result.content)
    }

    @Test
    fun `script mode matches by contains keyword`() {
        val client = MockAiChatClient(scriptProps("classpath:ai/mock-responses.json"))
        val result = client.chat(
            AiChatRequest.of(listOf(AiMessage.user("我要转人工")), "any-op")
        )
        assertEquals("""{"reply":"已为您转接人工客服","handoff_required":true}""", result.content)
    }

    @Test
    fun `script mode rotates unconditional fallback entries in order`() {
        val client = MockAiChatClient(scriptProps("classpath:ai/mock-responses.json"))
        val request = AiChatRequest.of(listOf(AiMessage.user("普通问题")), "any-op")
        assertEquals("兜底第一条", client.chat(request).content)
        assertEquals("兜底第二条", client.chat(request).content)
        assertEquals("兜底第一条", client.chat(request).content) // 轮转
    }

    @Test
    fun `structured parses matched json into target class`() {
        val client = MockAiChatClient(scriptProps("classpath:ai/mock-responses.json"))
        val parsed = client.chatStructured(
            AiChatRequest.of(listOf(AiMessage.user("hi")), "example-structured"),
            MockReply::class.java
        )
        assertEquals("你好，我是 mock 客服", parsed.reply)
    }

    @Test
    fun `structured invalid json throws PARSE_FAILED`() {
        val client = MockAiChatClient(fixedProps("不是 JSON"))
        val ex = assertThrows(AiChatException::class.java) {
            client.chatStructured(AiChatRequest.of(listOf(AiMessage.user("q")), "op"), MockReply::class.java)
        }
        assertEquals(AiChatException.Code.PARSE_FAILED, ex.code)
    }

    @Test
    fun `script mode without script-file throws CONFIG_ERROR`() {
        val client = MockAiChatClient(scriptProps(""))
        val ex = assertThrows(AiChatException::class.java) {
            client.chat(AiChatRequest.of(listOf(AiMessage.user("q")), "op"))
        }
        assertEquals(AiChatException.Code.CONFIG_ERROR, ex.code)
    }
}
