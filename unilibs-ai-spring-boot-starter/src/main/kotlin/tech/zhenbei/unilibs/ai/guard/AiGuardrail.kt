package tech.zhenbei.unilibs.ai.guard

import tech.zhenbei.unilibs.ai.client.AiChatRequest
import tech.zhenbei.unilibs.ai.client.AiChatResult

/**
 * 护栏挂点（P2，设计 §5.1；概念地图"安全护栏"的输入/输出两道框架挂点）。
 *
 * <p>实现为 Spring Bean 时自动收集注入全部 AiChatClient 实现，**无关闭开关**——安全件
 * 不设开关，下线即移除 Bean。实现可以是关键词表、内容安全 API、或外部策略下发；
 * 框架只提供统一挂点与拦截语义。
 *
 * <p>拦截语义：违规 → `AiChatException(CONTENT_FILTER)`（message 含 rule/reason）并发布
 * 失败 AiCallRecord。INPUT 道在模型调用前短路（零调用零 token）；OUTPUT 道对每次生成
 * 拦截（护栏违规不进结构化反馈重试——与 [tech.zhenbei.unilibs.ai.client.AiOutputValidator]
 * 的分工：validator 管"输出不合法可修复"，护栏管"内容不允许不可重试"）。
 *
 * <p>行为道（工具白名单/审批）等 tool calling 引入后再挂；`stream` 入口不设防（文档明示）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
interface AiGuardrail {

    /** 输入道：调用模型前检查；返回 null 放行 */
    fun checkInput(request: AiChatRequest): AiGuardrailViolation? = null

    /** 输出道：每次生成结果返回前检查；返回 null 放行 */
    fun checkOutput(request: AiChatRequest, result: AiChatResult): AiGuardrailViolation? = null
}

/** 护栏三道中的哪一道（行为道预留） */
enum class AiGuardrailLane {
    INPUT,
    OUTPUT
}

/** 护栏违规：rule 进异常与记录的标识，reason 为人读详情 */
class AiGuardrailViolation(
    val lane: AiGuardrailLane,
    val rule: String,
    val reason: String
) {
    override fun toString(): String = "guardrail[$rule] ${lane.name} blocked: $reason"
}
