package tech.zhenbei.unilibs.ai.client

/**
 * 批量执行的单项结果（设计 §12.2）。**逐项隔离失败**：一项失败不影响其他项，
 * 失败详情在本对象的 [failure] 中，批量方法本身永不抛出。
 *
 * <p>非 sealed、可空字段 + 查询方法——Java 消费方友好。普通调用（chatAll）成功项装
 * [result]；结构化调用（structuredAll）成功项装 [value]（按 targetClass 强转即可）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class AiBatchOutcome(
    /** 对应请求列表的下标（结果按下标有序返回） */
    val index: Int,

    /** chatAll 的成功结果；structuredAll 成功时为 null（值在 [value]） */
    val result: AiChatResult?,

    /** structuredAll 的成功值（类型为调用方传入的 targetClass）；chatAll 时为 null */
    val value: Any?,

    /** 失败详情（[AiChatException]）；成功时为 null。非 AiChatException 的意外异常会被包成 PROVIDER_ERROR */
    val failure: AiChatException?
) {

    val isSuccess: Boolean
        get() = failure == null

    fun resultOrNull(): AiChatResult? = result

    fun failureOrNull(): AiChatException? = failure

    /** structuredAll 成功值（类型为 targetClass）；Kotlin 便捷入口 */
    @Suppress("UNCHECKED_CAST")
    fun <T> structuredOrNull(): T? = value as T?

    companion object {

        @JvmStatic
        fun success(index: Int, result: AiChatResult): AiBatchOutcome =
            AiBatchOutcome(index, result, null, null)

        @JvmStatic
        fun structuredSuccess(index: Int, value: Any): AiBatchOutcome =
            AiBatchOutcome(index, null, value, null)

        @JvmStatic
        fun failure(index: Int, failure: AiChatException): AiBatchOutcome =
            AiBatchOutcome(index, null, null, failure)
    }
}
