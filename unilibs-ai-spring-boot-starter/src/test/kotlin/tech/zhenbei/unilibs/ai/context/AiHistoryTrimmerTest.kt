package tech.zhenbei.unilibs.ai.context

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.ai.client.AiMessage

class AiHistoryTrimmerTest {

    @Test
    fun `keeps system prefix unconditionally and recent messages within caps`() {
        val history = listOf(
            AiMessage.system("你是客服"),                       // 3 tokens（12 chars/4）
            AiMessage.user("1".repeat(8)),                      // 2
            AiMessage.assistant("2".repeat(8)),                 // 2
            AiMessage.user("3".repeat(8)),                      // 2
            AiMessage.assistant("4".repeat(8))                  // 2
        )

        val trimmed = AiHistoryTrimmer.trim(history, maxMessages = 2, tokenBudget = 100)

        assertEquals(
            listOf(AiMessage.system("你是客服"), AiMessage.user("3".repeat(8)), AiMessage.assistant("4".repeat(8))),
            trimmed
        )
    }

    @Test
    fun `respects token budget dropping oldest body messages first`() {
        val history = listOf(
            AiMessage.system("sys"),                                    // 1 token
            AiMessage.user("a".repeat(400)),                            // 100
            AiMessage.assistant("b".repeat(400)),                       // 100
            AiMessage.user("c".repeat(400))                             // 100
        )

        // 预算 150：system(1) + 最近 user(100) 放得下，更早的 assistant(100) 放不下 → 丢弃
        val trimmed = AiHistoryTrimmer.trim(history, maxMessages = 10, tokenBudget = 150)

        assertEquals(listOf(AiMessage.system("sys"), AiMessage.user("c".repeat(400))), trimmed)
    }

    @Test
    fun `falls back to system plus last user when budget fits nothing`() {
        val history = listOf(
            AiMessage.system("sys"),
            AiMessage.assistant("a".repeat(4000)),
            AiMessage.user("b".repeat(4000))
        )

        // 哪条正文都放不下（预算 10）→ 保底 system + 最后一条 user
        val trimmed = AiHistoryTrimmer.trim(history, maxMessages = 5, tokenBudget = 10)

        assertEquals(listOf(AiMessage.system("sys"), AiMessage.user("b".repeat(4000))), trimmed)
    }

    @Test
    fun `body-only history without user message degrades to empty`() {
        val history = listOf(AiMessage.assistant("a".repeat(400)), AiMessage.assistant("b".repeat(400)))
        val trimmed = AiHistoryTrimmer.trim(history, maxMessages = 5, tokenBudget = 1)
        assertTrue(trimmed.isEmpty())
    }

    @Test
    fun `rejects invalid caps`() {
        assertThrows(IllegalArgumentException::class.java) {
            AiHistoryTrimmer.trim(listOf(AiMessage.user("q")), maxMessages = 0, tokenBudget = 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AiHistoryTrimmer.trim(listOf(AiMessage.user("q")), maxMessages = 1, tokenBudget = 0)
        }
    }

    @Test
    fun `tokens estimate rounds up per four chars`() {
        assertEquals(0, AiTokens.estimate(""))
        assertEquals(1, AiTokens.estimate("ab"))
        assertEquals(1, AiTokens.estimate("abcd"))
        assertEquals(2, AiTokens.estimate("abcde"))
        assertEquals(
            2,
            AiTokens.estimate(listOf(AiMessage.user("ab"), AiMessage.assistant("abcd")))
        )
    }
}
