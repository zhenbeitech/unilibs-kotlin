package tech.zhenbei.unilibs.ai.context

import tech.zhenbei.unilibs.ai.client.AiMessage
import tech.zhenbei.unilibs.ai.client.AiMessage.Companion.ROLE_SYSTEM
import tech.zhenbei.unilibs.ai.client.AiMessage.Companion.ROLE_USER

/**
 * 会话历史按预算裁剪（设计 §12.4）——brain 多轮窗口 / 会话分析素材共用。
 *
 * <p>存储归消费方（如 CRM 的 kefu_ai_replies），本工具只做"取最近 N 条且不超预算"这一件事。
 * 策略：
 * <ul>
 *   <li>前缀 system 消息（人设/指令）**无条件保留**；</li>
 *   <li>其后按时间序从最新往回收，直到条数达 maxMessages 或 token 预算（[AiTokens] 口径）
 *       用尽——注意保序：最终列表保持原始顺序；</li>
 *   <li>非 system 消息一条都放不下时保底 system + 最后一条 user（保证调用总能进行；
 *       无 user 消息时退化为仅 system）。</li>
 * </ul>
 *
 * <p>纯函数、确定性，无 IO。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
object AiHistoryTrimmer {

    /**
     * @param messages    原始历史（system 前缀 + 对话正文，任意角色混排也容忍——仅前缀连续 system 特殊保留）
     * @param maxMessages 非 system 消息的最大保留条数（≥1）
     * @param tokenBudget 全部保留消息（含 system）的 token 预算（≥1）
     */
    @JvmStatic
    fun trim(messages: List<AiMessage>, maxMessages: Int, tokenBudget: Int): List<AiMessage> {
        require(maxMessages >= 1) { "maxMessages must be >= 1 (got $maxMessages)" }
        require(tokenBudget >= 1) { "tokenBudget must be >= 1 (got $tokenBudget)" }

        val systemPrefix = messages.takeWhile { it.role == ROLE_SYSTEM }
        val body = messages.drop(systemPrefix.size)

        var budget = tokenBudget - AiTokens.estimate(systemPrefix)
        val keptFromEnd = ArrayDeque<AiMessage>(body.size)
        for (message in body.asReversed()) {
            if (keptFromEnd.size >= maxMessages) break
            val cost = AiTokens.estimate(message)
            if (budget - cost < 0) break
            budget -= cost
            keptFromEnd.addFirst(message)
        }

        if (keptFromEnd.isEmpty()) {
            // 保底：system + 最后一条 user（无 user 则仅 system）
            val lastUser = body.lastOrNull { it.role == ROLE_USER }
            return if (lastUser != null) systemPrefix + lastUser else systemPrefix
        }
        return systemPrefix + keptFromEnd.toList()
    }
}
