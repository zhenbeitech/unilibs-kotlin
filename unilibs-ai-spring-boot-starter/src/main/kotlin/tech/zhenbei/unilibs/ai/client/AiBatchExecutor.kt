package tech.zhenbei.unilibs.ai.client

/**
 * 批量执行入口（P1，设计 §12.2）——会话分析调度（夜间几百会话 × 结构化分析）的框架级支撑，
 * scheduler 不再自建线程池/背压/限流。
 *
 * <p>语义：
 * <ul>
 *   <li>并发执行（`unilibs.ai.concurrency.max-concurrent` 封顶，虚拟线程底座）；</li>
 *   <li>逐项隔离失败：单项异常进入该项 outcome，不影响其他项，方法本身**永不抛出**；</li>
 *   <li>结果按下标有序返回；空列表入参返回空列表；</li>
 *   <li>单次调用内部仍走 [AiChatClient]（分类重试 + per-provider 限流全部继承）。</li>
 * </ul>
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
interface AiBatchExecutor {

    /** 并发执行普通调用，逐项隔离失败 */
    fun chatAll(requests: List<AiChatRequest>): List<AiBatchOutcome>

    /** 并发执行结构化调用（解析/校验失败进该项 outcome，不抛出） */
    fun <T : Any> structuredAll(requests: List<AiChatRequest>, targetClass: Class<T>): List<AiBatchOutcome>
}
