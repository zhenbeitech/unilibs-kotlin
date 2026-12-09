package tech.zhenbei.unilibs.ai.client

/**
 * 结构化输出的语义约束校验（P1，设计 §12.3）——closed-vocab 打标等场景的数据质量闸门。
 *
 * <p>JSON 解析成功 ≠ 语义合法（标签不在词表内照样能反序列化成功）。validator 在解析之后
 * 把关：返回 null 表示合法；返回非 null 违规描述会进入反馈重试 prompt（一次），重试后
 * 仍违规抛 `AiChatException(INVALID_OUTPUT)`。
 *
 * <p>例（会话打标词表约束）：
 * ```java
 * AiOutputValidator<SessionAnalysis> vocabulary = value ->
 *     VOCABULARY.containsAll(value.tags()) ? null : "tags 必须是词表的子集: " + VOCABULARY;
 * ```
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
fun interface AiOutputValidator<T> {

    /** @return null=合法；非 null=违规描述（进反馈 prompt 与最终异常 message） */
    fun validate(value: T): String?
}
